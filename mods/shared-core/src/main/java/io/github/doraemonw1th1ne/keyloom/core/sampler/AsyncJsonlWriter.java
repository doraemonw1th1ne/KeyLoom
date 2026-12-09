package io.github.doraemonw1th1ne.keyloom.core.sampler;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Objects;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Crash-safe single-daemon-thread JSONL writer that appends and flushes each record sequentially.
 */
public final class AsyncJsonlWriter implements AutoCloseable {
    private static final String POISON_PILL = new String("__KEYLOOM_POISON__");
    private static final long CLOSE_JOIN_TIMEOUT_MS = 2000L;

    private final Path outputPath;
    private final BlockingQueue<String> queue = new LinkedBlockingQueue<>();
    private final AtomicBoolean closed = new AtomicBoolean(false);
    private final Thread worker;
    private volatile Throwable lastError;

    public AsyncJsonlWriter(Path outputPath) throws IOException {
        this.outputPath = Objects.requireNonNull(outputPath, "outputPath must not be null");
        Path parent = outputPath.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        BufferedWriter writer = Files.newBufferedWriter(
            outputPath,
            StandardCharsets.UTF_8,
            StandardOpenOption.CREATE,
            StandardOpenOption.APPEND
        );
        this.worker = new Thread(() -> runLoop(writer), "keyloom-jsonl-writer");
        this.worker.setDaemon(true);
        this.worker.start();
    }

    /**
     * Enqueues an already-serialized single-line JSON record without blocking the caller thread.
     */
    public boolean enqueue(String jsonLine) {
        if (closed.get() || jsonLine == null) {
            return false;
        }
        return queue.offer(jsonLine);
    }

    public Path getOutputPath() {
        return outputPath;
    }

    public Throwable getLastError() {
        return lastError;
    }

    private void runLoop(BufferedWriter writer) {
        try (writer) {
            while (true) {
                String line = queue.take();
                if (line == POISON_PILL) {
                    writer.flush();
                    break;
                }
                writer.write(line);
                writer.newLine();
                writer.flush();
            }
        } catch (InterruptedException ignored) {
            Thread.currentThread().interrupt();
        } catch (Throwable err) {
            this.lastError = err;
        }
    }

    @Override
    public void close() {
        if (!closed.compareAndSet(false, true)) {
            return;
        }
        queue.offer(POISON_PILL);
        try {
            worker.join(CLOSE_JOIN_TIMEOUT_MS);
        } catch (InterruptedException ignored) {
            Thread.currentThread().interrupt();
        }
    }
}
