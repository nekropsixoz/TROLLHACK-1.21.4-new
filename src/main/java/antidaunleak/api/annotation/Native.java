package antidaunleak.api.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface Native {
    Type type() default Type.NONE;
    
    enum Type {
        NONE,
        VMProtectBeginUltra,
        VMProtectBegin,
        VMProtectEnd
    }
}