package pers.tany.yukinoaapi.interfacepart.entity;

import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.LivingEntity;

/**
 * 生物属性操作相关
 * <p>
 * 1.9 及以上走 Bukkit 属性接口，1.7.10、1.8 读写实体 NBT（需要 NBT-API）。
 * </p>
 */
public interface ILivingEntityAttributes {

    /**
     * 获取这个生物的最大生命值
     *
     * @param livingEntity 涉及的生物
     * @return 最大生命值
     */
    static double getMaxHealth(LivingEntity livingEntity) {
        if (AttributeLookup.available()) {
            AttributeInstance instance = AttributeLookup.instance(livingEntity, AttributeLookup.maxHealth());
            return instance == null ? -1 : instance.getBaseValue();
        }
        return LegacyAttributeNbt.getBase(livingEntity, LegacyAttributeNbt.MAX_HEALTH, -1);
    }

    /**
     * 设置这个生物的最大生命值
     *
     * @param livingEntity 涉及的生物
     * @param maxHealth    最大生命值
     */
    static void setMaxHealth(LivingEntity livingEntity, double maxHealth) {
        setMaxHealth(livingEntity, maxHealth, true);
    }

    /**
     * 设置这个生物的最大生命值
     *
     * @param livingEntity 涉及的生物
     * @param maxHealth    最大生命值
     * @param restore      是否恢复值满血
     */
    static void setMaxHealth(LivingEntity livingEntity, double maxHealth, boolean restore) {
        if (AttributeLookup.available()) {
            AttributeInstance instance = AttributeLookup.instance(livingEntity, AttributeLookup.maxHealth());
            if (instance != null) {
                instance.setBaseValue(maxHealth);
                if (restore) {
                    livingEntity.setHealth(instance.getValue());
                }
            }
            return;
        }
        LegacyAttributeNbt.setBase(livingEntity, LegacyAttributeNbt.MAX_HEALTH, maxHealth);
        if (restore) {
            livingEntity.setHealth(livingEntity.getMaxHealth());
        }
    }

    /**
     * 获取这个生物的移动速度
     *
     * @param livingEntity 涉及的生物
     * @return 移动速度
     */
    static double getMovementSpeed(LivingEntity livingEntity) {
        if (AttributeLookup.available()) {
            AttributeInstance instance = AttributeLookup.instance(livingEntity, AttributeLookup.movementSpeed());
            return instance == null ? 0 : instance.getBaseValue();
        }
        return LegacyAttributeNbt.getBase(livingEntity, LegacyAttributeNbt.MOVEMENT_SPEED, 0);
    }

    /**
     * 设置这个生物的移动速度
     *
     * @param livingEntity  涉及的生物
     * @param movementSpeed 移动速度
     */
    static void setMovementSpeed(LivingEntity livingEntity, double movementSpeed) {
        if (AttributeLookup.available()) {
            AttributeInstance instance = AttributeLookup.instance(livingEntity, AttributeLookup.movementSpeed());
            if (instance != null) {
                instance.setBaseValue(movementSpeed);
            }
            return;
        }
        LegacyAttributeNbt.setBase(livingEntity, LegacyAttributeNbt.MOVEMENT_SPEED, movementSpeed);
    }
}

final class AttributeLookup {

    private static final Object MAX_HEALTH;
    private static final Object MOVEMENT_SPEED;

    static {
        Object maxHealth = null;
        Object movementSpeed = null;
        try {
            Class<?> attributeClass = Class.forName("org.bukkit.attribute.Attribute");
            // 1.21.3 起 Attribute 从枚举改成接口，常量去掉了 GENERIC_ 前缀
            maxHealth = constant(attributeClass, "MAX_HEALTH", "GENERIC_MAX_HEALTH");
            movementSpeed = constant(attributeClass, "MOVEMENT_SPEED", "GENERIC_MOVEMENT_SPEED");
            LivingEntity.class.getMethod("getAttribute", attributeClass);
        } catch (Throwable e) {
            maxHealth = null;
            movementSpeed = null;
        }
        MAX_HEALTH = maxHealth;
        MOVEMENT_SPEED = movementSpeed;
    }

    private AttributeLookup() {
    }

    static boolean available() {
        return MAX_HEALTH != null && MOVEMENT_SPEED != null;
    }

    static Object maxHealth() {
        return MAX_HEALTH;
    }

    static Object movementSpeed() {
        return MOVEMENT_SPEED;
    }

    static AttributeInstance instance(LivingEntity livingEntity, Object attribute) {
        return livingEntity.getAttribute((Attribute) attribute);
    }

    private static Object constant(Class<?> attributeClass, String... names) throws ReflectiveOperationException {
        for (String name : names) {
            try {
                return attributeClass.getField(name).get(null);
            } catch (NoSuchFieldException ignored) {
            }
        }
        throw new NoSuchFieldException(names[0]);
    }
}
