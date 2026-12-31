package onon1101.lendingsystem.infrastructure.image;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

@Component
public class FfmpegImageConverter implements ImageConverter {

    private static final Logger log =
            LoggerFactory.getLogger(FfmpegImageConverter.class);

    private static final long MAX_OUTPUT_BYTES =
            5L * 1024 * 1024;

    private final String executable;
    private final long timeoutSeconds;
    private final Semaphore permits;

    public FfmpegImageConverter(
            @Value("${lending.ffmpeg.executable:ffmpeg}")
            String executable,

            @Value("${lending.ffmpeg.timeout-seconds:10}")
            long timeoutSeconds,

            @Value("${lending.ffmpeg.max-concurrency:2}")
            int maxConcurrency) {

        if (timeoutSeconds <= 0 || maxConcurrency <= 0) {
            throw new IllegalArgumentException(
                    "Invalid FFmpeg configuration");
        }

        this.executable = executable;
        this.timeoutSeconds = timeoutSeconds;
        this.permits = new Semaphore(maxConcurrency);
    }

    @Override
    public Mono<ValidatedImage> toSquareWebp(
            ValidatedImage image,
            int size,
            int quality) {

        return Mono.fromCallable(
                        () -> convert(image, size, quality))
                .subscribeOn(Schedulers.boundedElastic());
    }

    private ValidatedImage convert(
            ValidatedImage image,
            int size,
            int quality) {

        if (size <= 0 || size > 2048) {
            throw new IllegalArgumentException(
                    "Invalid image dimensions");
        }

        if (quality < 1 || quality > 100) {
            throw new IllegalArgumentException(
                    "Invalid WebP quality");
        }

        if (!permits.tryAcquire()) {
            throw new ImageConversionException(
                    "FFmpeg is busy");
        }

        Path directory = null;
        Path input = null;
        Path output = null;

        Process process = null;

        try {
            directory = Files.createTempDirectory(
                    "lending-image-");

            input = directory.resolve("input");
            output = directory.resolve("output.webp");

            Files.write(input, image.bytes());

            String inputFormat = inputFormat(
                    image.contentType());

            String filter =
                    "crop='min(iw,ih)':'min(iw,ih)',"
                            + "scale=" + size + ":" + size
                            + ":flags=lanczos,setsar=1";

            ProcessBuilder builder = new ProcessBuilder(
                    executable,
                    "-hide_banner",
                    "-loglevel", "error",
                    "-nostdin",
                    "-y",

                    "-threads", "1",
                    "-protocol_whitelist", "file",
                    "-f", inputFormat,
                    "-i", input.toAbsolutePath().toString(),

                    "-map", "0:v:0",
                    "-vf", filter,
                    "-frames:v", "1",
                    "-map_metadata", "-1",

                    "-an",
                    "-sn",
                    "-dn",

                    "-c:v", "libwebp",
                    "-quality", Integer.toString(quality),
                    "-threads", "1",

                    "-f", "webp",
                    output.toAbsolutePath().toString());

            builder.redirectOutput(
                    ProcessBuilder.Redirect.DISCARD);

            builder.redirectError(
                    ProcessBuilder.Redirect.DISCARD);

            process = builder.start();

            boolean finished = process.waitFor(
                    timeoutSeconds,
                    TimeUnit.SECONDS);

            if (!finished) {
                throw new ImageConversionException(
                        "FFmpeg conversion timed out");
            }

            if (process.exitValue() != 0) {
                throw new ImageConversionException(
                        "FFmpeg exited with code "
                                + process.exitValue());
            }

            if (!Files.isRegularFile(output)) {
                throw new ImageConversionException(
                        "FFmpeg did not produce an image");
            }

            long outputSize = Files.size(output);

            if (outputSize <= 0
                    || outputSize > MAX_OUTPUT_BYTES) {

                throw new ImageConversionException(
                        "Invalid WebP output size");
            }

            byte[] bytes = Files.readAllBytes(output);

            return new ValidatedImage(
                    bytes,
                    "image/webp");

        } catch (InterruptedException exception) {

            Thread.currentThread().interrupt();

            throw new ImageConversionException(
                    "FFmpeg conversion interrupted",
                    exception);

        } catch (IOException exception) {

            throw new ImageConversionException(
                    "Failed to execute FFmpeg",
                    exception);

        } finally {

            try {
                if (process != null && process.isAlive()) {
                    process.destroyForcibly();

                    try {
                        process.waitFor(2, TimeUnit.SECONDS);
                    } catch (InterruptedException exception) {
                        Thread.currentThread().interrupt();
                    }
                }

                deleteQuietly(output);
                deleteQuietly(input);
                deleteQuietly(directory);

            } finally {
                permits.release();
            }
        }
    }

    private static String inputFormat(String contentType) {

        return switch (contentType) {
            case "image/jpeg" -> "jpeg_pipe";
            case "image/png" -> "png_pipe";
            case "image/webp" -> "webp_pipe";

            default -> throw new ImageConversionException(
                    "Unsupported image format");
        };
    }

    private static void deleteQuietly(Path path) {

        if (path == null) {
            return;
        }

        try {
            Files.deleteIfExists(path);
        } catch (IOException exception) {
            log.warn(
                    "Failed to remove temporary image file: {}",
                    path,
                    exception);
        }
    }
}
