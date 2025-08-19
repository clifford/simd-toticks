package org.example.agent;

import org.agrona.MutableDirectBuffer;
import org.agrona.concurrent.Agent;
import org.agrona.concurrent.MessageHandler;
import org.agrona.concurrent.UnsafeBuffer;
import org.agrona.concurrent.ringbuffer.OneToOneRingBuffer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.example.core.OrderMatch.MSG_TYPE_ID;

public class PositionKeeperAgent implements Agent {
    private static final Logger LOGGER = LoggerFactory.getLogger(PositionKeeperAgent.class.getName());
    public static final int MESSAGE_COUNT_LIMIT = 1;
    private static final int FLOW_CHECK_MASK = (1024 * 1024 * 8) - 1;
    private static final int ORDER_MATCH_MESSAGE_LENGTH = 128;
    private final OneToOneRingBuffer inputRingBuffer;
    private final AtomicBoolean running;
    private long messageCounter = 0;
    private final MessageHandler messageHandler = this::processMessage;

    private final List<String> messageBatch = new ArrayList<>(MESSAGE_COUNT_LIMIT);


    public PositionKeeperAgent(final OneToOneRingBuffer inputRingBuffer,
                               final AtomicBoolean running, List<String> users, List<String> instruments) {
        this.inputRingBuffer = inputRingBuffer;
        this.running = running;
    }

    @Override
    public int doWork() throws Exception {
        if (!running.get()) {
            LOGGER.info("Position Keeper Agent shutdown");
            return 0;
        }
        if ((messageCounter & FLOW_CHECK_MASK) == 0) {
            LOGGER.info("Position Keeper Agent: processed {} messages", messageCounter);
        }

        int messagesRead = inputRingBuffer.read(messageHandler, MESSAGE_COUNT_LIMIT);

        // Process the batch
//        if (!messageBatch.isEmpty()) {
//            processBatch(messageBatch);
//        }
        messageCounter += messagesRead;
        return messagesRead;
    }

    /**
     * Message Handler, passed into the OneToOneRingBuffer
      * @param msgTypeId
     * @param mutableDirectBuffer
     * @param offset
     * @param length
     */
    private void processMessage(final int msgTypeId, final MutableDirectBuffer mutableDirectBuffer, final int offset, final int length) {
        if (msgTypeId == MSG_TYPE_ID) {
//            positionKeeper.process(mutableDirectBuffer, offset, length, null);
        }
    }

    @Override
    public String roleName() {
        return "PositionKeeperAgent";

    }

    @Override
    public void onClose() {
        LOGGER.info("Position Keeper agent closed");
        Agent.super.onClose();
    }

}
