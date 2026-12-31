package me.armorhud;

/** Добавка к состоянию рендера предмета: лежит ли он на блоке. */
public interface ItemGround {
    void armorhud$set(boolean onGround, boolean near);

    boolean armorhud$onGround();

    boolean armorhud$near();
}
