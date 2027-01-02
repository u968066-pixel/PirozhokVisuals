package ru.pirozhok.pv.port.api;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import ru.pirozhok.pv.port.Category;
import ru.pirozhok.pv.port.ModuleRiskLevel;

@Retention(RetentionPolicy.RUNTIME)
public @interface ModuleRegister {
    String name();
    String description();
    Category category();
    ModuleRiskLevel[] riskLevels() default {};
}
