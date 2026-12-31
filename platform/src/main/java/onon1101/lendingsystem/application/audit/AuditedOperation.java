package onon1101.lendingsystem.application.audit;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Audits reactive mutations which do not use a command-specific audit policy. */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface AuditedOperation {
    String value();

    /** Only this explicitly selected identifier is read; request bodies are never logged. */
    int targetArgument() default -1;

    String targetProperty() default "";
}
