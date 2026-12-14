package pers.tany.yukinoaapi.interfacepart.entity;

import de.tr7zw.nbtapi.NBTEntity;
import de.tr7zw.nbtapi.iface.ReadWriteNBT;
import de.tr7zw.nbtapi.iface.ReadWriteNBTCompoundList;
import org.bukkit.entity.LivingEntity;

// 1.7.10、1.8 没有 Bukkit 属性接口才走这里；NBT-API 的引用都放在这个类里，没装 NBT-API 的新版本不会加载到它
final class LegacyAttributeNbt {

    static final String MAX_HEALTH = "generic.maxHealth";
    static final String MOVEMENT_SPEED = "generic.movementSpeed";

    private LegacyAttributeNbt() {
    }

    static double getBase(LivingEntity livingEntity, String name, double missing) {
        ReadWriteNBT attribute = find(livingEntity, name);
        return attribute == null ? missing : attribute.getDouble("Base");
    }

    static void setBase(LivingEntity livingEntity, String name, double value) {
        ReadWriteNBT attribute = find(livingEntity, name);
        if (attribute != null) {
            attribute.setDouble("Base", value);
        }
    }

    private static ReadWriteNBT find(LivingEntity livingEntity, String name) {
        NBTEntity nbtEntity = new NBTEntity(livingEntity);
        ReadWriteNBTCompoundList list = nbtEntity.getCompoundList("Attributes");
        String snake = name.equals(MAX_HEALTH) ? "generic.max_health" : "generic.movement_speed";
        for (ReadWriteNBT compound : list) {
            String attributeName = compound.getString("Name");
            if (attributeName.contains(name) || attributeName.contains(snake)) {
                return compound;
            }
        }
        return null;
    }
}
