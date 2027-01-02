package ru.pirozhok.pv.systems.modules.modules.utils;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Встроенные схемы ферм. Координаты относительно игрока: ферма начинается в двух блоках по +X. */
final class FarmSchematics {
    record Block(int x, int y, int z, String key) { }

    private final Map<String, Block> blocks = new LinkedHashMap<>();

    private void put(int x, int y, int z, String name) {
        blocks.put(x + " " + y + " " + z, new Block(x + 3, y, z, "block.minecraft." + name));
    }

    private List<Block> sorted() {
        List<Block> list = new ArrayList<>(blocks.values());
        list.sort(java.util.Comparator.comparingInt(Block::y));
        return list;
    }

    /** 4 кактуса, водосбор по бокам, две воронки и два сундука. */
    static List<Block> cactus() {
        FarmSchematics f = new FarmSchematics();
        for (int x = 0; x <= 7; x++) for (int z = -1; z <= 1; z++) f.put(x, 0, z, x == 7 && z != 0 ? "hopper" : "stone");
        for (int z : new int[]{-1, 1}) f.put(8, 0, z, "chest");
        for (int x = -1; x <= 8; x++) for (int z : new int[]{-2, 2}) f.put(x, 1, z, "glass");
        for (int z = -1; z <= 1; z++) {
            f.put(-1, 1, z, "glass");
            f.put(8, 1, z, "glass");
        }
        for (int x = 0; x <= 7; x++) f.put(x, 1, 0, x % 2 == 0 ? "sand" : "glass");
        for (int z : new int[]{-1, 1}) f.put(0, 1, z, "water");
        for (int x = 0; x <= 6; x += 2) f.put(x, 2, 0, "cactus");
        f.put(-1, 2, 1, "cobblestone");
        for (int x = -1; x <= 6; x++) f.put(x, 3, 1, "cobblestone");
        return f.sorted();
    }

    /** 7 стеблей тростника с поршнями и наблюдателями, сбор водой в воронку. */
    static List<Block> sugarCane() {
        FarmSchematics f = new FarmSchematics();
        for (int x = 0; x <= 7; x++) f.put(x, 0, 0, x == 7 ? "hopper" : "stone");
        f.put(8, 0, 0, "chest");
        for (int x = -1; x <= 8; x++) f.put(x, 1, -1, "glass");
        f.put(-1, 1, 0, "glass");
        f.put(8, 1, 0, "glass");
        f.put(7, 1, 1, "glass");
        f.put(0, 1, 0, "water");
        for (int x = 0; x <= 6; x++) {
            f.put(x, 1, 1, "dirt");
            f.put(x, 2, 1, "sugar_cane");
            f.put(x, 2, -1, "glass");
            f.put(x, 3, -1, "glass");
            f.put(x, 3, 2, "piston");
            f.put(x, 3, 3, "stone");
            f.put(x, 4, 2, "observer");
            f.put(x, 4, 3, "redstone_wire");
        }
        return f.sorted();
    }
}
