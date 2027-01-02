package fr.cantale.plugin.crate;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** Un nombre de tirages fixé avant le premier gain. */
public final class CrateBatch {
    private CrateBatch() {}
    public static boolean allowed(CrateType type, boolean rightStation, int slot, int quantity) {
        return rightStation && slot >= 0 && slot < 9 && quantity > 0 && quantity <= 99
                && (type == CrateType.VOTE || type == CrateType.RARE || type == CrateType.EPIC);
    }
    static <T> List<T> rolls(int count, Supplier<T> roll) {
        if(count < 1 || count > 99) throw new IllegalArgumentException("Pile invalide");
        List<T> result=new ArrayList<>(count);
        for(int i=0;i<count;i++)result.add(roll.get());
        return result;
    }
}
