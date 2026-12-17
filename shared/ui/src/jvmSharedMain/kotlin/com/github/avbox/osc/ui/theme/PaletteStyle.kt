package com.github.avbox.osc.ui.theme

/**
 * 调色板风格。
 *
 * 原先直接使用 material-kolor 的 PaletteStyle 枚举，但 material-kolor 5.0.1
 * 编译时依赖 material-color-utilities 5.x 的 com.materialkolor.scheme.DynamicScheme，
 * 而 Miuix 0.9.5 会引入 material-color-utilities 6.1.0（DynamicScheme 已迁移到
 * com.materialkolor.dynamiccolor），导致运行时 NoClassDefFoundError。
 * 这里保留同名枚举以兼容已保存的设置值（按 name 序列化），配色生成改为直接调用
 * material-color-utilities 6.1.0 的 API。
 */
enum class PaletteStyle {
    TonalSpot,
    Neutral,
    Vibrant,
    Expressive,
    Rainbow,
    FruitSalad,
    Monochrome,
    Fidelity,
    Content,
}
