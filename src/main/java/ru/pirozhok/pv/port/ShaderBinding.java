package ru.pirozhok.pv.port;

public interface ShaderBinding {
    ShaderSurface getESP();
    String resolve();
    boolean check();
}
