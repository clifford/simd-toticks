package org.example.util;

import org.agrona.IoUtil;
import org.agrona.concurrent.ringbuffer.ManyToOneRingBuffer;
import org.agrona.concurrent.ringbuffer.OneToOneRingBuffer;
import org.agrona.concurrent.ringbuffer.RingBufferDescriptor;
import org.agrona.concurrent.UnsafeBuffer;

import java.io.File;
import java.nio.MappedByteBuffer;

public class PersistentRingBufferFactory {

    public static OneToOneRingBuffer createOneToOneRingBufferWithSize(int bufferSize) {
        int totalSize = bufferSize + RingBufferDescriptor.TRAILER_LENGTH;

        // IoUtil.mapNewFile creates properly aligned memory
        MappedByteBuffer mappedBuffer = IoUtil.mapNewFile(
                new File("/tmp/onetooneringbuffer-" + System.nanoTime() + ".tmp"),
                totalSize
        );

        UnsafeBuffer buffer = new UnsafeBuffer(mappedBuffer);
        return new OneToOneRingBuffer(buffer);
    }

    public static ManyToOneRingBuffer createManyToOneRingBufferWithSize(int bufferSize) {
        int totalSize = bufferSize + RingBufferDescriptor.TRAILER_LENGTH;

        // IoUtil.mapNewFile creates properly aligned memory
        MappedByteBuffer mappedBuffer = IoUtil.mapNewFile(
                new File("/tmp/manytooneringbuffer-" + System.nanoTime() + ".tmp"),
                totalSize
        );

        UnsafeBuffer buffer = new UnsafeBuffer(mappedBuffer);
        return new ManyToOneRingBuffer(buffer);
    }

}
