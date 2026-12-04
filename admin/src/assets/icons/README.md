# SVG 图标（雪碧图）约定

- 文件放本目录，按用途分目录（`action` / `brand` / `menu` / `org` / `status` / `system`）。
- `symbolId` 由 `vite.config.ts` 的 `createSvgIconsPlugin` 按 `svg-[dir]-[name]` 生成（如 `brand/sys-logo.svg` → `svg-brand-sys-logo`），
  `SvgIcon` 的 `name` 传这个 id，`color` 决定图标颜色。
- 线性图标统一写 `stroke="currentColor"`（或 `fill="currentColor"`），颜色由 `SvgIcon` 的 `color` 传入，如 `color="var(--ui-primary)"`。

## 两个已知限制（`vite-plugin-svg-icons`）

1. **不要用 `stroke` 上白色/固定色**：插件构建时会把 svg 里第一个 `stroke="..."` 无条件改写成 `currentColor`，
   "彩底白线"类图形会变成线与底同色、看不出来。这种图形请用等宽填充几何（`fill="#ffffff"`）画，参考 `brand/sys-logo.svg`。
2. **svg 里不要写 XML 注释**：注释中出现 `--`（例如 `var(--ui-primary)`）会让文件成为非法 XML，
   编辑器、设计工具、在线预览都会打不开。需要说明请写在本文件或提交信息里。
