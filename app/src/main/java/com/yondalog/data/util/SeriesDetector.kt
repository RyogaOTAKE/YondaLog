package com.yondalog.data.util

/**
 * Kindleタイトルからシリーズ名を抽出するユーティリティ。
 *
 * 除去ステップ:
 *  1. 【...】内の補足情報（シリーズ名ラベル、電子特典情報など）
 *  2. 全角括弧の数字 ＋ オプションのサブタイトル: （32）、（32）:死神の掌
 *  3. 半角括弧の数字 ＋ オプションのサブタイトル: (32)、(32):死神の掌
 *  4. 残った半角括弧内容（出版社名など）: (角川コミックス・エース)
 *  5. 第?N巻/話/冊 ＋ 以降のテキスト: 7巻、第2話、10巻 (...)
 *  6. スペース ＋ 数字 ＋ 以降のテキスト: " 10 ゲーマー..." " 3 魍魎戦記..."
 *  7. 非単語文字直後の数字 ＋ 以降のテキスト: "日本語4 海外編"（スペースなし数字）
 */
object SeriesDetector {

    // 【】内の補足情報
    private val fullWidthBracketRegex = Regex("""【[^】]*】""")

    // （数字）＋ オプションのコロン＋後続
    private val fullWidthParenNumberRegex = Regex("""（\d+）(?:[：:].+)?""")

    // (数字) ＋ オプションのコロン＋後続
    private val halfWidthParenNumberRegex = Regex("""\(\d+\)(?::.+)?""")

    // 残った半角括弧内容（出版社名など）
    private val halfWidthParenRegex = Regex("""\([^)]+\)""")

    // 第?N巻/話/冊 ＋ 以降全て
    private val volumeWordRegex = Regex("""(?:第\s*)?\d+\s*(?:巻|話|冊).*""")

    // スペース ＋ 数字 ＋ 以降（末尾へ）
    private val spaceNumberSuffixRegex = Regex("""\s+\d+(?:\s.*)?$""")

    // 非単語文字直後の数字 ＋ 以降（末尾へ）: "タイトル4 サブタイトル"
    private val attachedNumberSuffixRegex = Regex("""(?<!\w)\d+(?:\s.*)?$""")

    // hasVolumeIndicator 判定用（上記パターンのいずれかにマッチするか）
    private val volumeIndicatorRegex = Regex(
        """【[^】]*】|（\d+）|\(\d+\)|(?:第\s*)?\d+\s*(?:巻|話|冊)|\s+\d+(?:\s|$)|(?<!\w)\d+(?:\s|$)"""
    )

    /** タイトルから巻数・補足情報を除いたシリーズ名を返す */
    fun extractSeriesTitle(title: String): String {
        var s = title
        s = fullWidthBracketRegex.replace(s, "")
        s = fullWidthParenNumberRegex.replace(s, "")
        s = halfWidthParenNumberRegex.replace(s, "")
        s = halfWidthParenRegex.replace(s, "")
        s = volumeWordRegex.replace(s, "")
        s = spaceNumberSuffixRegex.replace(s, "")
        s = attachedNumberSuffixRegex.replace(s, "")
        return s.trim().replace(Regex("""\s{2,}"""), " ")
    }

    /** タイトルに巻数インジケータが含まれるかどうか */
    fun hasVolumeIndicator(title: String): Boolean {
        return volumeIndicatorRegex.containsMatchIn(title)
    }
}
