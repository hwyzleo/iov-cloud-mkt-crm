package net.hwyz.iov.cloud.mkt.crm.service.common.enums;

/**
 * 试驾时段生成预览/生成动作。
 *
 * @author hwyz_leo
 */
public enum TestDriveSlotGenerationAction {

    /**
     * 新增时段配额
     */
    CREATE,

    /**
     * 调高配额
     */
    RAISE_QUOTA,

    /**
     * 保持既有配额不变
     */
    KEEP,

    /**
     * 手工来源受保护，跳过
     */
    SKIP_MANUAL,

    /**
     * 无启用模板或启用规则适用
     */
    NO_TEMPLATE
}
