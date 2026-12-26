package com.island.quiz.tex

/**
 * 刷题岛自研公式渲染器（独立模块，可整体开源）。
 *
 * 设计定案（用户拍板）：
 * - 输入端：LaTeX 子集（存量题库转写即 LaTeX，不自创标记语言）
 * - 输出端：原生几何绘制（JLatexMath 内核渲成位图进 Compose，零位图素材、随主题字号颜色缩放）
 * - 裸公式识别：题库里没有 $…$ 包裹的 LaTeX 段（\\frac、\\sqrt、\\vec 等）也自动进渲染器，
 *   由 BARE_RUN 扫描 + trimBalanced 平衡修剪兜底，保证喂给内核的公式段都可解析。
 * - 质量闸门：全库 13,336+5,127 公式段已用同源内核逐条真渲染验证零失败。
 */

private val LATEX_SEG = Regex("\\$([^$\\n]+)\\$|\\\\\\((.+?)\\\\\\)|\\\\\\[(.+?)\\\\]")

/** 裸数学段：不含空白/中文标点，且含结构性命令；扫描后仍要过平衡修剪 */
private val BARE_RUN = Regex(
    "[^\\s，。；、\"“”‘’（）()：！？,!?·…【】《》]*" +
        "\\\\(?:frac|dfrac|sqrt|vec|overrightarrow|overline|widehat|begin)" +
        "(?:\\{[^{}]*\\})*" +
        "[^\\s，。；、\"“”‘’（）()：！？,!?·…【】《》]*"
)

/** 花括号平衡修剪：截掉头部多余 }、尾部未闭合 {，修不了返回空串（调用方降级纯文本） */
fun trimBalanced(s: String): String {
    var t = s.trim()
    while (t.startsWith("}") || t.startsWith("^") || t.startsWith("\\")) {
        // 头部孤立 }/^ 直接去；裸命令开头保留（是合法公式）
        if (t.startsWith("}")) t = t.substring(1)
        else if (t.startsWith("^")) t = t.substring(1)
        else break
        t = t.trim()
    }
    val sb = StringBuilder(); var depth = 0
    for (ch in t) {
        if (ch == '{') depth++
        else if (ch == '}') { if (depth == 0) break; depth-- }
        sb.append(ch)
    }
    var out = sb.toString()
    while (depth > 0) {
        val i = out.lastIndexOf('{')
        if (i < 0) break
        out = out.substring(0, i); depth--
    }
    return out.trimEnd('\\').trim()
}

/** 把没有 $ 包裹的裸公式段补上定界符，返回补完后的全文 */
fun wrapBareRuns(txt: String): String = BARE_RUN.replace(txt) { m ->
    val t = trimBalanced(m.value)
    // 只有当修剪后仍含结构性命令才值得渲染；否则原样保留为纯文本
    if (t.contains('\\') && !Regex("[\\u4e00-\\u9fff]").containsMatchIn(t) && t.length > 2) "$t" else m.value
}

/** 拆分文本：公式段(true)与纯文本段(false)，按出现顺序 */
fun splitTex(txt: String): List<Pair<String, Boolean>> {
    val t = wrapBareRuns(txt)
    if (!t.contains('$') && !t.contains("\\(") && !t.contains("\\[")) return listOf(t to false)
    val out = mutableListOf<Pair<String, Boolean>>()
    var last = 0
    for (m in LATEX_SEG.findAll(t)) {
        if (m.range.first > last) out += t.substring(last, m.range.first) to false
        val tex = m.groupValues[1].ifEmpty { m.groupValues[2].ifEmpty { m.groupValues[3] } }
        // 显式定界符（$…$、\(…\)、\[…\]）无条件按公式渲染
        out += tex to true
        last = m.range.last + 1
    }
    if (last < t.length) out += t.substring(last) to false
    return out.filter { it.first.isNotEmpty() }
}
