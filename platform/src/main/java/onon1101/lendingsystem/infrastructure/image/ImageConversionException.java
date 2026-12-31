package onon1101.lendingsystem.infrastructure.image;

public final class ImageConversionException extends RuntimeException{


    public ImageConversionException(String message) {
        super(message);
    }

    public ImageConversionException(String message, Throwable cause) {
        super(message, cause);
    }
}
