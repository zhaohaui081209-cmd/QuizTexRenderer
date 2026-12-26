# QuizTexRenderer — 刷题岛自研公式渲染器

LaTeX 子集进 → 原生几何绘制出的公式位图。为刷题岛 App 而生，但无 App 业务耦合，可独立集成。

## 组成
- `MathRender.kt`：纯逻辑层（无 Compose 依赖）
  - `splitTex()`：把混排文本拆成「纯文本段 / 公式段」
  - `wrapBareRuns()`：**裸公式识别**——没写 `$…$` 的 `\frac`、`\sqrt`、`\vec` 等 LaTeX 段也自动进渲染器
  - `trimBalanced()`：花括号平衡修剪，断口公式自动截到合法形态，修不了降级纯文本，**永不裸奔**
- `TexWidgets.compose.kt`：Jetpack Compose 渲染层
  - `TexImage()`：公式→位图（随正文字号/颜色缩放），内核解不出时降级为无定界符文本
  - `TexFlowText()`：题干/选项/解析统一混排入口
  - `MathPreview()`：列表卡片高度受限预览
- 内核：`ru.noties:jlatexmath-android`（JLatexMath 渲染成 Drawable）

## 质量闸门（上线标准）
全库 20,904 题、18,463 个公式段（显式 $…$ 13,336 + 裸公式 5,127）已用同源内核逐条真渲染验证 **零失败** 才发布。

## 集成
把两个 .kt 文件拷入项目，加依赖 `implementation("ru.noties:jlatexmath-android:0.1.0")` 即可。
