package me.armorhud;

/** Ступень вспышки урона, записанная в состояние рендера существа. */
public interface HitColorState {
    int armorhud$hitLevel();

    void armorhud$hitLevel(int level);
}
