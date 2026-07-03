package net.rky.rkymod.util;

public interface PlayerDataAccessor {
    int rkymod$getModLevel();
    void rkymod$setModLevel(int val);
    int rkymod$getModEx();
    void rkymod$setModEx(int val);
    int rkymod$getEnchantmentPoints();
    void rkymod$setEnchantmentPoints(int val);
    void rkymod$sync();
}
