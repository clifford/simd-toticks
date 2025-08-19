package org.example.agent;

import org.agrona.concurrent.AgentRunner;
import org.agrona.concurrent.BackoffIdleStrategy;
import org.agrona.concurrent.IdleStrategy;
import org.agrona.concurrent.ringbuffer.OneToOneRingBuffer;
import org.example.util.PersistentRingBufferFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

public class Main {
    private static final Logger LOGGER = LoggerFactory.getLogger(MatchingAgent.class.getName());
    private static final int RING_BUFFER_CAPACITY = 1024 * 1024;
    public static List<String> INSTRUMENTS = List.of("BTCEURP", "ETHEURP", "SOLEURP", "XRPEURP");
    public static List<String> USERS = List.of("S0C00001", "S0C00002", "S0C00003", "S0C00004");

    public static void main(String[] args) throws Exception {
        final IdleStrategy idleStrategyMatchingAgent = new BackoffIdleStrategy();
        final IdleStrategy idleStrategyPositionKeeperAgent = new BackoffIdleStrategy();
        final IdleStrategy idleStrategyPositionUpdateAgent = new BackoffIdleStrategy();
        final OneToOneRingBuffer oneToOneRingBuffer = PersistentRingBufferFactory.createOneToOneRingBufferWithSize(RING_BUFFER_CAPACITY);
        final AtomicBoolean running = new AtomicBoolean(true);

        final MatchingAgent matchingAgent = new MatchingAgent(oneToOneRingBuffer, running);
        final PositionKeeperAgent positionKeeperAgent = new PositionKeeperAgent(oneToOneRingBuffer,
                running, USERS, INSTRUMENTS);

        final AgentRunner matchingAgentRunner = new AgentRunner(idleStrategyMatchingAgent, Throwable::printStackTrace,
                null, matchingAgent);
        final AgentRunner positionKeeperAgentRunner = new AgentRunner(idleStrategyPositionKeeperAgent, Throwable::printStackTrace,
                null, positionKeeperAgent);

        LOGGER.info("System started. Press Ctrl-C to shutdown gracefully ...");

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            System.out.println("Shutdown signal received, stopping agents...");
            running.set(false);

            try {
                matchingAgentRunner.close();
                positionKeeperAgentRunner.close();
            } catch (Exception e) {
                System.err.println("Error during shutdown" + e);
            }
        }));

        System.out.println("Starting Agents...");
        AgentRunner.startOnThread(positionKeeperAgentRunner);
        AgentRunner.startOnThread(matchingAgentRunner);
    }
}
