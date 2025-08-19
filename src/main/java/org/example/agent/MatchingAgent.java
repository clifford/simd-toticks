package org.example.agent;

import org.agrona.MutableDirectBuffer;
import org.agrona.concurrent.Agent;
import org.agrona.concurrent.UnsafeBuffer;
import org.agrona.concurrent.ringbuffer.OneToOneRingBuffer;
import org.example.core.InstrumentMapping;
import org.example.core.OrderMatch;
import org.example.core.UserMapping;
import org.example.sbe.MessageHeaderEncoder;
import org.example.sbe.OrderMatchEncoder;
import org.example.sbe.Side;
import org.example.util.OrderMatchGenerator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.example.agent.Main.INSTRUMENTS;
import static org.example.agent.Main.USERS;
import static org.example.core.OrderMatch.MSG_TYPE_ID;

public class MatchingAgent implements Agent {
    private static final Logger LOGGER = LoggerFactory.getLogger(MatchingAgent.class.getName());
    private static final long LOG_INTERVAL = 1024 * 1024;
    private static final int FLOW_CHECK_MASK = (1024 * 1024 * 8) - 1;
    private static final long FLOW_CHECK_INTERVAL_NS = TimeUnit.SECONDS.toNanos(1);
    public static final int ORDER_MATCH_COUNT_DEFAULT = 262_144;
    private final OneToOneRingBuffer ringBuffer;
    private final AtomicBoolean running;
    private final ByteBuffer byteBuffer = ByteBuffer.allocate(128);
    private final MutableDirectBuffer messageBuffer;
    private long messageCounter = 0;
    private int orderMatchIndex = 0;
    private static List<OrderMatch> orderMatches;
    private int orderMatchCount = ORDER_MATCH_COUNT_DEFAULT;
    private long lastMessageCount, lastFlowCheckTime;
    // Pre-computed byte arrays for maximum performance
    private static int maxMessageSize = 0;
    private static MutableDirectBuffer orderMatchMutableDirectBuffer;
    private static final MessageHeaderEncoder messageHeaderEncoder = new MessageHeaderEncoder();
    private static final OrderMatchEncoder orderMatchEncoder = new OrderMatchEncoder();
    private static final List<MessageInfo> messageInfos;
    private static UserMapping userMapping = new UserMapping(USERS);
    private static InstrumentMapping instrumentMapping = new InstrumentMapping(INSTRUMENTS);

    static {
        orderMatchMutableDirectBuffer = new UnsafeBuffer(new byte[ORDER_MATCH_COUNT_DEFAULT * 1024]);
        messageInfos = new ArrayList<>(ORDER_MATCH_COUNT_DEFAULT);

        try {
            // Generate and pre-serialize all messages to byte arrays
            if (orderMatches == null) {
                orderMatches = OrderMatchGenerator.generateRandomOrderMatches(ORDER_MATCH_COUNT_DEFAULT);
            }
            encodeOrderMatches(orderMatches);
            LOGGER.info(String.format("Pre-serialized %d OrderMatch messages, max size: %d bytes",
                    messageInfos.size(), maxMessageSize));
        } catch (Exception e) {
            LOGGER.error("Failed to initialize MatchingAgent: " + e.getMessage());
            throw new RuntimeException("Failed to initialize MatchingAgent", e);
        }
    }

    public MatchingAgent(final OneToOneRingBuffer ringBuffer, final AtomicBoolean running) {
        this(ringBuffer, running, null);
    }

    public MatchingAgent(final OneToOneRingBuffer ringBuffer, final AtomicBoolean running, List<OrderMatch> orderMatches) {
        this.ringBuffer = ringBuffer;
        this.running = running;
        messageBuffer = new UnsafeBuffer(byteBuffer);
        if (orderMatches != null) {
            this.orderMatches = orderMatches;
            encodeOrderMatches(orderMatches);
            this.orderMatchCount = orderMatches.size();
        }
    }

    @Override
    public int doWork() throws Exception {
        if (!running.get()) {
            LOGGER.info("Matching Agent shutdown");
            return 0;
        }

        MessageInfo messageInfo = nextOrderMatch();

        orderMatchMutableDirectBuffer.getBytes(messageInfo.offset, messageBuffer, 0, messageInfo.length);

        if(LOGGER.isDebugEnabled()) {
            byte[] tempBuffer = new byte[messageInfo.length];
            messageBuffer.getBytes(0, tempBuffer);
            String testString = new String(tempBuffer, StandardCharsets.UTF_8);
        }

        if (ringBuffer.write(MSG_TYPE_ID, messageBuffer, 0, messageInfo.length)) {
            messageCounter++;
            if ((messageCounter & FLOW_CHECK_MASK) == 0) {
                int size = ringBuffer.size();
                int capacity = ringBuffer.capacity();
                LOGGER.info("Matching Agent: flow rate: {} ({} / {})", flowRate(), size, capacity);

                if (LOGGER.isDebugEnabled()) {
                    LOGGER.info("Matching Agent published: {}", messageCounter);
                }
            }
            return 1;
        }

        return 0;
    }

    private MessageInfo nextOrderMatch() {
        MessageInfo messageInfo = messageInfos.get(orderMatchIndex);

        orderMatchIndex = (orderMatchIndex + 1) % orderMatchCount;
        return messageInfo;
    }

    public boolean isBackpressureDetected() {
        double utilization = (double) ringBuffer.size() / ringBuffer.capacity();
        return utilization > 0.8; // 80% full = backpressure
    }

    private long flowRate() {
        // Only check every 1,048,576 messages (very low overhead)
        long currentTime = System.nanoTime();

        if (currentTime - lastFlowCheckTime >= FLOW_CHECK_INTERVAL_NS) {
            long messagesDelta = messageCounter - lastMessageCount;
            double timeDeltaSeconds = (currentTime - lastFlowCheckTime) / (double) FLOW_CHECK_INTERVAL_NS;

            long currentFlowRate = (long) (messagesDelta / timeDeltaSeconds);

            lastFlowCheckTime = currentTime;
            lastMessageCount = messageCounter;
            return currentFlowRate;
        }
        return 0;
    }

    private static void encodeOrderMatches(final List<OrderMatch> orderMatches) {
        int offset = 0;
        for(OrderMatch orderMatch : orderMatches) {
//            OrderMatch orderMatchInternal = new OrderMatch(
//                    userMapping.getUserIndex(orderMatch.usr),
//                    instrumentMapping.getInstrumentIndex(orderMatch.cur),
//                    orderMatch.side,
//                    orderMatch.qty,
//                    orderMatch.price);

            orderMatchEncoder.wrapAndApplyHeader(orderMatchMutableDirectBuffer, offset, messageHeaderEncoder)
                    .usr(orderMatch.usr)
                    .cur(orderMatch.cur)
                    .side(Side.valueOf(orderMatch.side));
            orderMatchEncoder.qty(orderMatch.qty);
            orderMatchEncoder.price(orderMatch.price);
            int headerLength = messageHeaderEncoder.encodedLength();
            int bodyLength = orderMatchEncoder.encodedLength();
            int messageLength = headerLength + bodyLength;

            messageInfos.add(new MessageInfo(offset, messageLength));
            offset += messageLength;

            if (offset >= orderMatchMutableDirectBuffer.capacity()) {
                throw new RuntimeException(String.format("Buffer overflow! Need larger buffer or fewer messages. capacity: [%d] used: [%d]",
                        orderMatchMutableDirectBuffer.capacity(),
                        offset));
            }
        }

    }

    @Override
    public String roleName() {
        return "MatchingAgent";
    }

    @Override
    public void onClose() {
        LOGGER.info("Matching agent closed");
        Agent.super.onClose();
    }

    record MessageInfo(int offset, int length) { }
}
