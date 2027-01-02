package ru.pirozhok.pv.systems.modules.modules.visual;

import ru.pirozhok.pv.cosmetics.CosmeticModels;
import ru.pirozhok.pv.systems.modules.Module;
import ru.pirozhok.pv.systems.modules.api.Category;
import ru.pirozhok.pv.systems.modules.api.ModuleManager;
import ru.pirozhok.pv.systems.modules.api.Register;
import ru.pirozhok.pv.systems.modules.settings.ModeSetting;

/** Локальная косметика: каждый слот включается отдельно, другие игроки её не видят. */
public final class PirozhokCosmetics {
    public abstract static class Slot extends Module {
        private final String[] items;
        private final ModeSetting item;

        Slot(String[] items) {
            this.items = items;
            this.item = add(new ModeSetting("Вариант", "item", "Какую модель показывать", items[0], items));
        }

        int index() {
            for (int i = 0; i < items.length; i++) if (items[i].equals(item.get())) return i;
            return 0;
        }

        static int selectedOf(Class<? extends Slot> type) {
            for (Module module : ModuleManager.getInstance().getAllModules()) {
                if (type.isInstance(module)) {
                    return module.isEnabled() && !ModuleManager.getInstance().isBlocked(module) ? ((Slot) module).index() : -1;
                }
            }
            return -1;
        }
    }

    @Register(name = "Меч", id = "cosmetic_sword", description = "Косметика: меч", category = Category.COSMETICS)
    public static final class Sword extends Slot {
        public Sword() { super(CosmeticModels.SWORDS); }
        public static int selected() { return selectedOf(Sword.class); }
    }

    @Register(name = "Крылья", id = "cosmetic_wings", description = "Косметика: крылья", category = Category.COSMETICS)
    public static final class Wings extends Slot {
        public Wings() { super(CosmeticModels.WINGS); }
        public static int selected() { return selectedOf(Wings.class); }
    }

    @Register(name = "Питомец", id = "cosmetic_pet", description = "Косметика: питомец", category = Category.COSMETICS)
    public static final class Pet extends Slot {
        public Pet() { super(CosmeticModels.PETS); }
        public static int selected() { return selectedOf(Pet.class); }
    }

    @Register(name = "Аура", id = "cosmetic_aura", description = "Косметика: аура", category = Category.COSMETICS)
    public static final class Aura extends Slot {
        public Aura() { super(CosmeticModels.AURAS); }
        public static int selected() { return selectedOf(Aura.class); }
    }

    @Register(name = "Головной убор", id = "cosmetic_hat", description = "Косметика: головной убор", category = Category.COSMETICS)
    public static final class Hat extends Slot {
        public Hat() { super(CosmeticModels.HATS); }
        public static int selected() { return selectedOf(Hat.class); }
    }

    private PirozhokCosmetics() {
    }
}
