package net.rky.rkymod.client;

public class ClientPlayerData {
    public static int level = 1;
    public static int ex = 0;
    public static int points = 0;

    public static int getRequiredXP() {
        return 100 + (level - 1) * 50;
    }
}
