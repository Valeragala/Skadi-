package dev.dimasik.client.system.scripting;


import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;

@Retention(RetentionPolicy.RUNTIME)
public @interface LuaExposed {
   String value() default "";
}
