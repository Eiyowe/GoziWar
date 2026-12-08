package com.goziwords.goziwar

import android.graphics.Bitmap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap

/* ==================== Pre-Baked Pixel-Art Bullet & Enemy Sprites ==================== */

internal fun bakePixelGrid(grid: Array<String>, palette: (Char) -> Int?): ImageBitmap {
    val rows = grid.size
    val cols = grid.maxOfOrNull { it.length } ?: 1
    var minR = rows
    var maxR = -1
    var minC = cols
    var maxC = -1
    for (r in 0 until rows) {
        val row = grid[r]
        for (c in row.indices) {
            if (palette(row[c]) != null) {
                if (r < minR) minR = r
                if (r > maxR) maxR = r
                if (c < minC) minC = c
                if (c > maxC) maxC = c
            }
        }
    }
    if (maxR < minR || maxC < minC) {
        return Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888).asImageBitmap()
    }
    val w = maxC - minC + 1
    val h = maxR - minR + 1
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    for (r in minR..maxR) {
        val row = grid[r]
        for (c in minC..maxC) {
            val argb = if (c < row.length) palette(row[c]) else null
            if (argb != null) bmp.setPixel(c - minC, r - minR, argb)
        }
    }
    return bmp.asImageBitmap()
}

internal data class PixelSpriteBank(
    val playerBullets: Map<PlayerShot, ImageBitmap>,
    val enemyBullets: Map<BulletStyle, ImageBitmap>,
    val enemies: Map<Int, ImageBitmap>
)

internal fun buildPixelSpriteBank(): PixelSpriteBank {
    val pBullets = mapOf(
        PlayerShot.FLAME_DART to bakePixelGrid(
            arrayOf(
                "...K...",
                "..KRK..",
                "..ROR..",
                ".KOYOK.",
                ".ROWWOR",
                ".OYYYO.",
                ".ROYYOR",
                ".KROORK",
                "..KRRK.",
                "..K.K..",
                "...K..."
            )
        ) { ch ->
            when (ch) {
                'K' -> 0xFF3B0A0A.toInt()
                'R' -> 0xFFEF4444.toInt()
                'O' -> 0xFFF97316.toInt()
                'Y' -> 0xFFFACC15.toInt()
                'W' -> 0xFFFFFBEB.toInt()
                else -> null
            }
        },
        PlayerShot.BANANA_CRESCENT to bakePixelGrid(
            arrayOf(
                "......KK...",
                ".....KBBK..",
                "....KYYYK..",
                "...KYYWYK..",
                "..KYYWYK...",
                ".KYYWYK....",
                ".KYWYYK....",
                ".KYYYK.....",
                "..KKK......"
            )
        ) { ch ->
            when (ch) {
                'K' -> 0xFF3B1E08.toInt()
                'B' -> 0xFF92400E.toInt()
                'Y' -> 0xFFFACC15.toInt()
                'W' -> 0xFFFEF9C3.toInt()
                else -> null
            }
        },
        PlayerShot.PAW_BLUE to bakePixelGrid(
            arrayOf(
                ".KK...KK...",
                "KCCK.KCCK..",
                "KCWK.KCWK..",
                ".KK.K.KK.KK",
                "KK.KCK.KCCK",
                "KCK.K..KCWK",
                ".K.KCCK.KK.",
                "..KCWWCK...",
                "..KCCCCK...",
                "...KKKK...."
            )
        ) { ch ->
            when (ch) {
                'K' -> 0xFF1E3A8A.toInt()
                'C' -> 0xFF60A5FA.toInt()
                'W' -> 0xFFEFF6FF.toInt()
                else -> null
            }
        },
        PlayerShot.PAW_HOMING to bakePixelGrid(
            arrayOf(
                ".KK...KK...",
                "KPPK.KPPK..",
                "KPWK.KPWK..",
                ".KK.K.KK.KK",
                "KK.KPK.KPPK",
                "KPK.K..KPWK",
                ".K.KPPK.KK.",
                "..KPWWPK...",
                "..KPPPPK...",
                "...KKKK...."
            )
        ) { ch ->
            when (ch) {
                'K' -> 0xFF701A75.toInt()
                'P' -> 0xFFF472B6.toInt()
                'W' -> 0xFFFDF2F8.toInt()
                else -> null
            }
        },
        PlayerShot.BUBBLE to bakePixelGrid(
            arrayOf(
                "..KKKKK..",
                ".KBBBBBK.",
                "KBWWCCCBK",
                "KBWCCCCBK",
                "KBCCCCCBK",
                "KBCCBBBCK",
                "KBBBBBBBK",
                ".KBBBBBK.",
                "..KKKKK.."
            )
        ) { ch ->
            when (ch) {
                'K' -> 0xFF0C4A6E.toInt()
                'B' -> 0xFF0284C7.toInt()
                'C' -> 0xFF38BDF8.toInt()
                'W' -> 0xFFE0F2FE.toInt()
                else -> null
            }
        },
        PlayerShot.TORPEDO_BUBBLE to bakePixelGrid(
            arrayOf(
                "...KKKKKKK...",
                "..KBBBBBBBK..",
                ".KBCCWWCCCBK.",
                "KBCCWWWCCCCBK",
                "KBCWWCCCCCCBK",
                "KBCCCCCCCCCBK",
                "KBCCCCBBBBBCK",
                "KBCCCBBBBBBBK",
                "KBBBBBBBBBBBK",
                ".KBBBBBBBBBK.",
                "..KBBBBBBBK..",
                "...KKKKKKK..."
            )
        ) { ch ->
            when (ch) {
                'K' -> 0xFF082F49.toInt()
                'B' -> 0xFF0369A1.toInt()
                'C' -> 0xFF38BDF8.toInt()
                'W' -> 0xFFFFFFFF.toInt()
                else -> null
            }
        },
        PlayerShot.GOLD_NEEDLE to bakePixelGrid(
            arrayOf(
                "..K..",
                ".KYK.",
                ".KWK.",
                "KOYOK",
                "KOWOK",
                "KOYOK",
                ".KOK.",
                ".KOK.",
                "..K.."
            )
        ) { ch ->
            when (ch) {
                'K' -> 0xFF451A03.toInt()
                'O' -> 0xFFF59E0B.toInt()
                'Y' -> 0xFFFACC15.toInt()
                'W' -> 0xFFFFFBEB.toInt()
                else -> null
            }
        },
        PlayerShot.GOLD_LANCE to bakePixelGrid(
            arrayOf(
                "...K...",
                "..KWK..",
                ".KOWOK.",
                "KOYWYOK",
                "KOOYOO.",
                "..KWK..",
                "..KYK..",
                "..KWK..",
                "..KYK..",
                "..KWK..",
                "..KYK..",
                "..KOK..",
                "..KOK..",
                "...K..."
            )
        ) { ch ->
            when (ch) {
                'K' -> 0xFF451A03.toInt()
                'O' -> 0xFFD97706.toInt()
                'Y' -> 0xFFFACC15.toInt()
                'W' -> 0xFFFFFFFF.toInt()
                else -> null
            }
        },
        PlayerShot.MANTIS_BLADE to bakePixelGrid(
            arrayOf(
                "...K...",
                "..KGK..",
                ".KGWK..",
                "KGLWGLK",
                "KGGLGGK",
                ".KG.GK.",
                "K....K."
            )
        ) { ch ->
            when (ch) {
                'K' -> 0xFF052E16.toInt()
                'G' -> 0xFF22C55E.toInt()
                'L' -> 0xFF86EFAC.toInt()
                'W' -> 0xFFF0FDF4.toInt()
                else -> null
            }
        },
        PlayerShot.MANTIS_SCYTHE to bakePixelGrid(
            arrayOf(
                "....KKKKKKKKK....",
                "..KKGGLLLLLGGKK..",
                ".KGGLLWWWWWLLGGK.",
                "KGGLLWGGGGGWLLGGK",
                "KGGLGGKKKKKGGLGGK",
                "KGGKK.......KKGGK",
                ".KK...........KK."
            )
        ) { ch ->
            when (ch) {
                'K' -> 0xFF052E16.toInt()
                'G' -> 0xFF16A34A.toInt()
                'L' -> 0xFF4ADE80.toInt()
                'W' -> 0xFFDCFCE7.toInt()
                else -> null
            }
        },
        PlayerShot.DUCK_PELLET to bakePixelGrid(
            arrayOf(
                "..KKKKK..",
                ".KYYYYYK.",
                "KYWYYEYYK",
                "KYYYYYYOO",
                "KYYYYYOOO",
                ".KYYYYKK.",
                "..KKKK..."
            )
        ) { ch ->
            when (ch) {
                'K' -> 0xFF422006.toInt()
                'E' -> 0xFF0F172A.toInt()
                'Y' -> 0xFFFACC15.toInt()
                'W' -> 0xFFFEF9C3.toInt()
                'O' -> 0xFFF97316.toInt()
                else -> null
            }
        },
        PlayerShot.DUCK_BIG to bakePixelGrid(
            arrayOf(
                "...KKKKKK....",
                "..KYYYYYYK...",
                ".KYWWYYYYYK..",
                "KYWYYYYEYYYK.",
                "KYYYYYYEYYOOO",
                "KYYYYYYYYOOOO",
                "KYYYYYYYYYKK.",
                ".KYYYYYYYK...",
                "..KKKKKKK...."
            )
        ) { ch ->
            when (ch) {
                'K' -> 0xFF422006.toInt()
                'E' -> 0xFF0F172A.toInt()
                'Y' -> 0xFFFACC15.toInt()
                'W' -> 0xFFFEF9C3.toInt()
                'O' -> 0xFFF97316.toInt()
                else -> null
            }
        },
        PlayerShot.DUCK_GIANT to bakePixelGrid(
            arrayOf(
                "....KKKKKKKKK....",
                "..KKYYYYYYYYYKK..",
                ".KYYWWYYYYYYYYYK.",
                ".KYWWYYYYYYYYYYK.",
                "KYYYYEKYYYYEKYYYK",
                "KYYYYKKYYYYKKYYYK",
                "KYYYYYYOOOOOYYYYK",
                "KYYYYYOOOOOOOYYYK",
                "KYYYYYOOOOOOOYYYK",
                ".KYYYYYOOOOOYYYK.",
                "..KYYYYYYYYYYYK..",
                "...KRRRRRRRRRK...",
                "....KKKKKKKKK...."
            )
        ) { ch ->
            when (ch) {
                'K' -> 0xFF2E1005.toInt()
                'E' -> 0xFFFFFFFF.toInt()
                'Y' -> 0xFFFACC15.toInt()
                'W' -> 0xFFFEF9C3.toInt()
                'O' -> 0xFFF97316.toInt()
                'R' -> 0xFFEA580C.toInt()
                else -> null
            }
        },
        PlayerShot.UFO_ORB to bakePixelGrid(
            arrayOf(
                "..KKKKK..",
                ".KPPPPPK.",
                "KPPLLLPPK",
                "KPLWWWLPP",
                "KPLWWWLPP",
                "KPPLLLPPK",
                ".KPPPPPK.",
                "..KKKKK.."
            )
        ) { ch ->
            when (ch) {
                'K' -> 0xFF3B0764.toInt()
                'P' -> 0xFF9333EA.toInt()
                'L' -> 0xFFD8B4FE.toInt()
                'W' -> 0xFFFAF5FF.toInt()
                else -> null
            }
        },
        PlayerShot.CROSS to bakePixelGrid(
            arrayOf(
                "...KKK...",
                "...KPK...",
                ".KKKWKKK.",
                "KPPWWWPPK",
                ".KKKWKKK.",
                "...KWK...",
                "...KPK...",
                "...KPK...",
                "...KKK..."
            )
        ) { ch ->
            when (ch) {
                'K' -> 0xFF2E1065.toInt()
                'P' -> 0xFFA855F7.toInt()
                'W' -> 0xFFF3E8FF.toInt()
                else -> null
            }
        },
        PlayerShot.TOMBSTONE to bakePixelGrid(
            arrayOf(
                "..KKKKKKK..",
                ".KSSSSSSSK.",
                "KSSSPWPPSSK",
                "KSSPPWPPSSK",
                "KSPWWWWWPSK",
                "KSSPPWPPSSK",
                "KSSPPWPPSSK",
                "KSSPPWPPSSK",
                "KSSDDDDDSSK",
                "KDDDDDDDDDK",
                "KKKKKKKKKKK"
            )
        ) { ch ->
            when (ch) {
                'K' -> 0xFF1E1B4B.toInt()
                'S' -> 0xFF94A3B8.toInt()
                'D' -> 0xFF475569.toInt()
                'P' -> 0xFF6B21A8.toInt()
                'W' -> 0xFFE9D5FF.toInt()
                else -> null
            }
        },
        PlayerShot.GHOST_FLAME to bakePixelGrid(
            arrayOf(
                "....KKK....",
                "...KBBBK...",
                "..KBCCCBK..",
                ".KBCWWWCBK.",
                "KBCWKWKWCBK",
                "KBCWWWWWCBC",
                "KBCCWWWCCBK",
                ".KBBCCCBKK.",
                "..KBB.BBK..",
                "...K...K..."
            )
        ) { ch ->
            when (ch) {
                'K' -> 0xFF1E1B4B.toInt()
                'B' -> 0xFF4F46E5.toInt()
                'C' -> 0xFF38BDF8.toInt()
                'W' -> 0xFFFFFFFF.toInt()
                else -> null
            }
        },
        PlayerShot.LZ_VULCAN to bakePixelGrid(
            arrayOf(
                "..K..",
                ".KRK.",
                "KRWRK",
                "KRWRK",
                "KRWRK",
                ".KRK.",
                "..K.."
            )
        ) { ch ->
            when (ch) {
                'K' -> 0xFF450A0A.toInt()
                'R' -> 0xFFEF4444.toInt()
                'W' -> 0xFFFFFFFF.toInt()
                else -> null
            }
        },
        PlayerShot.LZ_MISSILE to bakePixelGrid(
            arrayOf(
                "..KKK..",
                ".KRRRK.",
                ".KWWWK.",
                "KWRWRWK",
                "KWRRRWK",
                ".KYYYK.",
                "..KYK.."
            )
        ) { ch ->
            when (ch) {
                'K' -> 0xFF290808.toInt()
                'R' -> 0xFFEF4444.toInt()
                'W' -> 0xFFF8FAFC.toInt()
                'Y' -> 0xFFFACC15.toInt()
                else -> null
            }
        },
        PlayerShot.EMP_RAIL_BANANA to bakePixelGrid(
            arrayOf(
                ".....KK...",
                "....KCCK..",
                "...KCYWCK.",
                "..KCYWWCK.",
                ".KCYWWCK..",
                ".KCYWCK...",
                ".KCYYCK...",
                "..KCCK....",
                "...KK....."
            )
        ) { ch ->
            when (ch) {
                'K' -> 0xFF082F49.toInt()
                'C' -> 0xFF22D3EE.toInt()
                'Y' -> 0xFFFACC15.toInt()
                'W' -> 0xFFFFFFFF.toInt()
                else -> null
            }
        },
        PlayerShot.PAW_BOOMERANG to bakePixelGrid(
            arrayOf(
                ".KK...KK...",
                "KCCK.KPPK..",
                "KCWK.KPWK..",
                ".KK.K.KK.KK",
                "KK.KCK.KCCK",
                "KPK.K..KCWK",
                ".K.KPWK.KK.",
                "..KPWWCK...",
                "..KCPPCP...",
                "...KKKK...."
            )
        ) { ch ->
            when (ch) {
                'K' -> 0xFF3B0764.toInt()
                'C' -> 0xFF22D3EE.toInt()
                'P' -> 0xFFF472B6.toInt()
                'W' -> 0xFFFFFFFF.toInt()
                else -> null
            }
        },
        PlayerShot.PRISM_BEAM to bakePixelGrid(
            arrayOf(
                "..K..",
                ".KCK.",
                ".KWK.",
                "KCWCK",
                "KLWLK",
                "KCWCK",
                ".KLK.",
                ".KCK.",
                ".KCK.",
                "..K.."
            )
        ) { ch ->
            when (ch) {
                'K' -> 0xFF083344.toInt()
                'C' -> 0xFF22D3EE.toInt()
                'L' -> 0xFFA5F3FC.toInt()
                'W' -> 0xFFFFFFFF.toInt()
                else -> null
            }
        },
        PlayerShot.VOID_ORB to bakePixelGrid(
            arrayOf(
                "..KKKKK..",
                ".KVVVVVK.",
                "KVVMWMVVK",
                "KVMWWWMVK",
                "KVMWWWMVK",
                "KVMMMMMVK",
                ".KVVVVVK.",
                "..KKKKK.."
            )
        ) { ch ->
            when (ch) {
                'K' -> 0xFF1E0A38.toInt()
                'V' -> 0xFF6B21A8.toInt()
                'M' -> 0xFFE879F9.toInt()
                'W' -> 0xFFFFFFFF.toInt()
                else -> null
            }
        },
        PlayerShot.SERAPH_FEATHER to bakePixelGrid(
            arrayOf(
                "...K...",
                "..KWK..",
                ".KGWOK.",
                "KGGWGGK",
                "KCWWWGK",
                ".KCWCK.",
                "..KCK..",
                "..KYK..",
                "...K..."
            )
        ) { ch ->
            when (ch) {
                'K' -> 0xFF422006.toInt()
                'G', 'Y' -> 0xFFFACC15.toInt()
                'O' -> 0xFFFDE047.toInt()
                'C' -> 0xFF38BDF8.toInt()
                'W' -> 0xFFFFFFFF.toInt()
                else -> null
            }
        },
        PlayerShot.ZHENG_RAIL to bakePixelGrid(
            arrayOf(
                "..K..",
                ".KCK.",
                "KCWCK",
                "KGWGK",
                "KCWCK",
                "KCGCK",
                "KCWCK",
                ".KGK.",
                ".KCK.",
                "..K.."
            )
        ) { ch ->
            when (ch) {
                'K' -> 0xFF0B132B.toInt()
                'C' -> 0xFF22D3EE.toInt()
                'G' -> 0xFFFACC15.toInt()
                'W' -> 0xFFFFFFFF.toInt()
                else -> null
            }
        },
        PlayerShot.ZHENG_BLADE to bakePixelGrid(
            arrayOf(
                "..KKKKK..",
                ".KGGGGGK.",
                "KGCCCCCGK",
                "KCWWWWWGK",
                ".KKCCCGGK",
                "...KKCKK.",
                "....KK..."
            )
        ) { ch ->
            when (ch) {
                'K' -> 0xFF0B132B.toInt()
                'C' -> 0xFF22D3EE.toInt()
                'G' -> 0xFFFACC15.toInt()
                'W' -> 0xFFFFFFFF.toInt()
                else -> null
            }
        },
        PlayerShot.RAT_HYPER_RAIL to bakePixelGrid(
            arrayOf(
                "..K..",
                ".KPK.",
                "KPWPK",
                "KGWCK",
                "KPWWK",
                "KCWPK",
                "KGWCK",
                "KPWPK",
                ".KPK.",
                "..K.."
            )
        ) { ch ->
            when (ch) {
                'K' -> 0xFF2E1065.toInt()
                'P' -> 0xFFE879F9.toInt()
                'G' -> 0xFFFACC15.toInt()
                'C' -> 0xFF22D3EE.toInt()
                'W' -> 0xFFFFFFFF.toInt()
                else -> null
            }
        },
        PlayerShot.RAT_PLASMA_ORB to bakePixelGrid(
            arrayOf(
                "..KKKKK..",
                ".KPPPPPK.",
                "KPGGWGGPK",
                "KPGWWWGPK",
                "KCWWWWWCk",
                "KPGWWWGPK",
                "KPPGGGPPK",
                ".KPPPPPK.",
                "..KKKKK.."
            )
        ) { ch ->
            when (ch) {
                'K', 'k' -> 0xFF2E1065.toInt()
                'P' -> 0xFFA855F7.toInt()
                'G' -> 0xFFFACC15.toInt()
                'C' -> 0xFF22D3EE.toInt()
                'W' -> 0xFFFFFFFF.toInt()
                else -> null
            }
        },
        PlayerShot.KAGERO_KUNAI to bakePixelGrid(
            arrayOf(
                "...K...",
                "..KRK..",
                "..ROR..",
                ".KRWRK.",
                ".KOWOK.",
                "..KRK..",
                "..KKK..",
                "...K..."
            )
        ) { ch ->
            when (ch) {
                'K' -> 0xFF1F0A0A.toInt()
                'R' -> 0xFFDC2626.toInt()
                'O' -> 0xFFFB923C.toInt()
                'W' -> 0xFFFEF08A.toInt()
                else -> null
            }
        },
        PlayerShot.KAGERO_FLAME to bakePixelGrid(
            arrayOf(
                "..KKKKK..",
                ".KRRRRRK.",
                "KROWWWORK",
                "KOWWWWWOK",
                ".KROOORK.",
                "..KKRKK..",
                "....K...."
            )
        ) { ch ->
            when (ch) {
                'K' -> 0xFF2B0909.toInt()
                'R' -> 0xFFEF4444.toInt()
                'O' -> 0xFFF97316.toInt()
                'W' -> 0xFFFFFFFF.toInt()
                else -> null
            }
        },
        PlayerShot.FULL_CANNON to bakePixelGrid(
            arrayOf(
                "..KKK..",
                ".KGGGK.",
                "KGWWWGK",
                "KEWWWEK",
                "KECCCEK",
                ".KEEEK.",
                "..KKK.."
            )
        ) { ch ->
            when (ch) {
                'K' -> 0xFF0F172A.toInt()
                'G' -> 0xFFFACC15.toInt()
                'E' -> 0xFF10B981.toInt()
                'C' -> 0xFF22D3EE.toInt()
                'W' -> 0xFFFFFFFF.toInt()
                else -> null
            }
        },
        PlayerShot.FULL_BEAM to bakePixelGrid(
            arrayOf(
                "..K..",
                ".KEK.",
                "KEWEK",
                "KCWCK",
                "KEWEK",
                "KCWCK",
                "KEWEK",
                ".KGK.",
                ".KEK.",
                "..K.."
            )
        ) { ch ->
            when (ch) {
                'K' -> 0xFF064E3B.toInt()
                'E' -> 0xFF10B981.toInt()
                'C' -> 0xFF34D399.toInt()
                'G' -> 0xFFFACC15.toInt()
                'W' -> 0xFFFFFFFF.toInt()
                else -> null
            }
        }
    )

    val eBullets = mapOf(
        BulletStyle.ORB to bakePixelGrid(
            arrayOf(
                "....KKKKK....",
                "..KKRRRRRKK..",
                ".KRRPWWWPPRK.",
                ".KRPWWWWWPRK.",
                "KRRPWWWWWPRRK",
                "KRRPPPPPPPRRK",
                "KRRPPPPPPPRRK",
                "KRRRRDDDDDRRK",
                ".KRRDDDDDRRK.",
                ".KRRRRRRRRRK.",
                "..KKRRRRRKK..",
                "....KKKKK...."
            )
        ) { ch ->
            when (ch) {
                'K' -> 0xFF450A0A.toInt()
                'D' -> 0xFFB91C1C.toInt()
                'R' -> 0xFFEF4444.toInt()
                'P' -> 0xFFFCA5A5.toInt()
                'W' -> 0xFFFFFFFF.toInt()
                else -> null
            }
        },
        BulletStyle.NEEDLE to bakePixelGrid(
            arrayOf(
                "....K....",
                "...KPK...",
                "...KWK...",
                "..KPWPK..",
                "..KLWLK..",
                ".KPLWLPK.",
                ".KPLWLPK.",
                ".KPPWPPK.",
                "..KPLPK..",
                "..KPPPK..",
                "...KPK...",
                "...KPK...",
                "....K...."
            )
        ) { ch ->
            when (ch) {
                'K' -> 0xFF2E1065.toInt()
                'P' -> 0xFF9333EA.toInt()
                'L' -> 0xFFD8B4FE.toInt()
                'W' -> 0xFFFFFFFF.toInt()
                else -> null
            }
        },
        BulletStyle.CHALK to bakePixelGrid(
            arrayOf(
                "..KKKKKKK..",
                ".KWWWWWWWK.",
                ".KWSSSSSWK.",
                ".KWWWRWWWK.",
                ".KWWWRWWWK.",
                ".KWWWWWWWK.",
                ".KSSSSSSSK.",
                ".KSSSSSSSK.",
                ".KSDDDDDSK.",
                "..KKKKKKK.."
            )
        ) { ch ->
            when (ch) {
                'K' -> 0xFF7F1D1D.toInt()
                'W' -> 0xFFF8FAFC.toInt()
                'S' -> 0xFFE2E8F0.toInt()
                'D' -> 0xFF94A3B8.toInt()
                'R' -> 0xFFF43F5E.toInt()
                else -> null
            }
        },
        BulletStyle.PETAL to bakePixelGrid(
            arrayOf(
                ".....KKK.....",
                "...KKPPPKK...",
                "..KPPWWWPpk..",
                ".KPPWWLWWPPK.",
                ".KPLWWLWWLPK.",
                "KMMPLLLLPMMMK",
                "KMMMPPPPMMMMK",
                ".KMMMMDMMMMK.",
                ".KMMDDDDMMMK.",
                "..KKMMMMMKK..",
                "....KKKKK...."
            )
        ) { ch ->
            when (ch) {
                'K', 'k' -> 0xFF4A044E.toInt()
                'p' -> 0xFFF472B6.toInt()
                'D' -> 0xFF831843.toInt()
                'M' -> 0xFFBE185D.toInt()
                'P' -> 0xFFF472B6.toInt()
                'L' -> 0xFFFBCFE8.toInt()
                'W' -> 0xFFFDF2F8.toInt()
                else -> null
            }
        },
        BulletStyle.RING to bakePixelGrid(
            arrayOf(
                "....KKKKKKK....",
                "..KKRRRRRRRKK..",
                ".KRRPPPPPPPRRK.",
                ".KRPWW...WWPRK.",
                "KRRP.......PRRK",
                "KRP...KWK...PRK",
                "KRP...WWW...PRK",
                "KRP...KWK...PRK",
                "KRRP.......PRRK",
                ".KRPWW...WWPRK.",
                ".KRRPPPPPPPRRK.",
                "..KKRRRRRRRKK..",
                "....KKKKKKK...."
            )
        ) { ch ->
            when (ch) {
                'K' -> 0xFF450A0A.toInt()
                'R' -> 0xFFF43F5E.toInt()
                'P' -> 0xFFFDA4AF.toInt()
                'W' -> 0xFFFFFFFF.toInt()
                else -> null
            }
        },
        BulletStyle.STAR to bakePixelGrid(
            arrayOf(
                "......K......",
                ".....KPK.....",
                ".....KWK.....",
                "....KPLPK....",
                "...KPPWPPK...",
                ".KKPPWWWPpKK.",
                "KPPPWWWWWPPPK",
                ".KKPPWWWPPKK.",
                "...KPPWPPK...",
                "....KPLPK....",
                ".....KWK.....",
                ".....KPK.....",
                "......K......"
            )
        ) { ch ->
            when (ch) {
                'K' -> 0xFF701A75.toInt()
                'p', 'P' -> 0xFFF472B6.toInt()
                'L' -> 0xFFFBCFE8.toInt()
                'W' -> 0xFFFFFFFF.toInt()
                else -> null
            }
        },
        BulletStyle.MOON to bakePixelGrid(
            arrayOf(
                "......KKKKKKK..",
                "....KKRRRRPPPK.",
                "..KKRRPPPWWWK..",
                ".KRRRPWWLLKK...",
                ".KRRPWLLKK.....",
                "KRRPWWK........",
                "KRRPWWK........",
                "KRRPWWK........",
                ".KRRPWLLKK.....",
                ".KRRRPWWLLKK...",
                "..KKRRPPPWWWK..",
                "....KKRRRRPPPK.",
                "......KKKKKKK.."
            )
        ) { ch ->
            when (ch) {
                'K' -> 0xFF500724.toInt()
                'R' -> 0xFFE11D48.toInt()
                'P' -> 0xFFFB7185.toInt()
                'L' -> 0xFFFECDD3.toInt()
                'W' -> 0xFFFFFFFF.toInt()
                else -> null
            }
        },
        BulletStyle.CLOCK to bakePixelGrid(
            arrayOf(
                ".....KKKKKKK.....",
                "...KKGGGGGGGKK...",
                "..KGPPPPPPPPPGK..",
                ".KGPPWWWWWWWPPGK.",
                ".KPWWWGWWWGWWWPK.",
                "KGWWWWWKWKWWWWWGK",
                "KGWWWWWWKWWWWWWGK",
                "KGPWWWWWKKKKWWPGK",
                "KGWWWWWWWWWWWWWGK",
                ".KPWWWGWWWGWWWPK.",
                ".KGPPWWWWWWWPPGK.",
                "..KGPPPPPPPPPGK..",
                "...KKGGGGGGGKK...",
                ".....KKKKKKK....."
            )
        ) { ch ->
            when (ch) {
                'K' -> 0xFF2E1065.toInt()
                'G' -> 0xFFFACC15.toInt()
                'P' -> 0xFFC084FC.toInt()
                'W' -> 0xFFFAF5FF.toInt()
                else -> null
            }
        },
        BulletStyle.HOURGLASS to bakePixelGrid(
            arrayOf(
                "..KKKKKKKKKKK..",
                ".KGGGGGGGGGGGK.",
                ".KPPPPPPPPPPPK.",
                "..KPWWWWWWWPK..",
                "...KPPGGGPPK...",
                "....KPPWPPK....",
                ".....KPKPK.....",
                "....KPPWPPK....",
                "...KPPLGLPPK...",
                "..KPPGGGGWPPK..",
                ".KPPPPPPPPPPPK.",
                ".KGGGGGGGGGGGK.",
                "..KKKKKKKKKKK.."
            )
        ) { ch ->
            when (ch) {
                'K' -> 0xFF2E1065.toInt()
                'G' -> 0xFFFDE047.toInt()
                'P' -> 0xFF9333EA.toInt()
                'L' -> 0xFFD8B4FE.toInt()
                'W' -> 0xFFFFFFFF.toInt()
                else -> null
            }
        },
        BulletStyle.EYE to bakePixelGrid(
            arrayOf(
                "....KKKKKKKKK....",
                "..KKPPPPPPPPPKK..",
                ".KPPWWWWKWWWWPPK.",
                "KPPWWLPKKKPLWWPPK",
                "KPWWLPKKWKKPLWWPK",
                "KPPWWLPKKKPLWWPPK",
                ".KPPWWWWKWWWWPPK.",
                "..KKPPPPPPPPPKK..",
                "....KKKKKKKKK...."
            )
        ) { ch ->
            when (ch) {
                'K' -> 0xFF1E1B4B.toInt()
                'P' -> 0xFFC084FC.toInt()
                'L' -> 0xFFF43F5E.toInt()
                'W' -> 0xFFFAF5FF.toInt()
                else -> null
            }
        },
        BulletStyle.BUBBLE to bakePixelGrid(
            arrayOf(
                "...KKKKKKK...",
                "..KPPPPPPPK..",
                ".KPPWWLLLPPK.",
                "KPWWLLLLLLLPK",
                "KPWLLLLLLLLPK",
                "KPLLLLLLPPPK.",
                ".KPPPPPPPPPK.",
                "..KPPPPPPPK..",
                "...KKKKKKK..."
            )
        ) { ch ->
            when (ch) {
                'K' -> 0xFF3B0764.toInt()
                'P' -> 0xFF7E22CE.toInt()
                'L' -> 0xFFC084FC.toInt()
                'W' -> 0xFFF3E8FF.toInt()
                else -> null
            }
        },
        BulletStyle.SLIME_SPLAT to bakePixelGrid(
            arrayOf(
                "..KK.......KK..",
                ".KPPK.KKK.KPPK.",
                ".KPPKKPPPKKPPK.",
                "KKPPPPWWLPPPPKK",
                ".KPPPWWLLLPPPK.",
                "KKPPPLLLLLPPPKK",
                "KPKKPPPPPPPKKPK",
                ".K..KPPKPPK..K.",
                "....KK...KK...."
            )
        ) { ch ->
            when (ch) {
                'K' -> 0xFF3B0764.toInt()
                'P' -> 0xFF9333EA.toInt()
                'L' -> 0xFFD8B4FE.toInt()
                'W' -> 0xFFFFFFFF.toInt()
                else -> null
            }
        },
        BulletStyle.SHARD to bakePixelGrid(
            arrayOf(
                ".....K.....",
                "....KYK....",
                "...KYWYK...",
                "..KYYWYYK..",
                ".KYYWWWYYK.",
                "KYYWWWWWYYK",
                ".KYYWWWYYK.",
                "..KYYWYYK..",
                "...KYWYK...",
                "...KYYYK...",
                "....KYK....",
                ".....K....."
            )
        ) { ch ->
            when (ch) {
                'K' -> 0xFF713F12.toInt()
                'Y' -> 0xFFFACC15.toInt()
                'W' -> 0xFFFFFFFF.toInt()
                else -> null
            }
        },
        BulletStyle.THORN to bakePixelGrid(
            arrayOf(
                "....K....",
                "...KMK...",
                "..KMMPK..",
                ".KMMPWMK.",
                "KMMMPWMMK",
                "KMMMKMMMK",
                ".KMM.MMK.",
                "..K...K.."
            )
        ) { ch ->
            when (ch) {
                'K' -> 0xFF4A044E.toInt()
                'M' -> 0xFF9D174D.toInt()
                'P' -> 0xFFEC4899.toInt()
                'W' -> 0xFFFCE7F3.toInt()
                else -> null
            }
        },
        BulletStyle.BLOOD_MOON to bakePixelGrid(
            arrayOf(
                ".....KKKKKKKKK.....",
                "...KKRRRRRRRRRKK...",
                "..KRRRRPPPPPPPRRK..",
                ".KRRPPWWWWPPDDDRRK.",
                ".KRRPPWWWPPPDDDRRK.",
                "KRRPPPPPPDDDDPRRRRK",
                "KRRPPPDDDDPPRRRRRRK",
                "KRRPPPDDDDPPRRRRRRK",
                "KRRPPPPPPPDDPRRRRRK",
                ".KRRPPPPPPPPRRRRRK.",
                ".KRRRRRPPPRRRRRRRK.",
                "..KRRRRRRRRRRRRRK..",
                "...KKRRRRRRRRRKK...",
                ".....KKKKKKKKK....."
            )
        ) { ch ->
            when (ch) {
                'K' -> 0xFF450A0A.toInt()
                'D' -> 0xFF991B1B.toInt()
                'R' -> 0xFFDC2626.toInt()
                'P' -> 0xFFFB7185.toInt()
                'W' -> 0xFFFFF1F2.toInt()
                else -> null
            }
        },
        BulletStyle.MOYIN_SCYTHE to bakePixelGrid(
            arrayOf(
                "....KKKKKKKKKKK....",
                "..KKPPPPPPPPPPPKK..",
                ".KPPWWWWLLLLWWWPpK.",
                "KPPWWLLLKKKKLLLWWPK",
                "KPPWWPPKK..KKPPWWPK",
                "KPPKKKK......KKKKPK",
                ".KK..............K."
            )
        ) { ch ->
            when (ch) {
                'K' -> 0xFF2E1065.toInt()
                'p', 'P' -> 0xFF9333EA.toInt()
                'L' -> 0xFFD8B4FE.toInt()
                'W' -> 0xFFFFFFFF.toInt()
                else -> null
            }
        }
    )

    val enemies = mapOf(
        0 to bakePixelGrid(
            arrayOf(
                ".K.....K.",
                "..K...K..",
                ".KPPPPPK.",
                "KPYPPPYPK",
                "KPPPPPPPK",
                ".KDPPPDK.",
                "K.K...K.K"
            )
        ) { ch ->
            when (ch) {
                'K' -> 0xFF1A0A1E.toInt()
                'P' -> 0xFFF472B6.toInt()
                'D' -> 0xFFBE185D.toInt()
                'Y' -> 0xFFFEF08A.toInt()
                else -> null
            }
        },
        1 to bakePixelGrid(
            arrayOf(
                "...KKKK...",
                ".KKLLLLKK.",
                "KLLPPPPPLK",
                "KLPYPPYPLK",
                "KLLPPPPPLK",
                "KPPPPPPPPK",
                "KP.KP.KP.K"
            )
        ) { ch ->
            when (ch) {
                'K' -> 0xFF1E1038.toInt()
                'P' -> 0xFFA855F7.toInt()
                'L' -> 0xFFE9D5FF.toInt()
                'Y' -> 0xFF38BDF8.toInt()
                else -> null
            }
        },
        2 to bakePixelGrid(
            arrayOf(
                "..KK...KK..",
                ".KRRRRRRRK.",
                "KRYRRRRRYRK",
                "KRRRCCCRRRK",
                "K.KRRRRRK.K",
                "..KK.R.KK..",
                ".K.......K."
            )
        ) { ch ->
            when (ch) {
                'K' -> 0xFF290808.toInt()
                'R' -> 0xFFEF4444.toInt()
                'Y' -> 0xFFFACC15.toInt()
                'C' -> 0xFF38BDF8.toInt()
                else -> null
            }
        },
        4 to bakePixelGrid(
            arrayOf(
                "....K....",
                "...KYK...",
                "..KPPPK..",
                ".KPWYWPK.",
                "KK.KPK.KK",
                "....K....",
                "...K.K..."
            )
        ) { ch ->
            when (ch) {
                'K' -> 0xFF2A0820.toInt()
                'P' -> 0xFFEC4899.toInt()
                'Y' -> 0xFFFACC15.toInt()
                'W' -> 0xFFFFFFFF.toInt()
                else -> null
            }
        },
        5 to bakePixelGrid(
            arrayOf(
                "...KKKKK...",
                ".KKSSSSSKK.",
                "KSSWWWWWSSK",
                "KSWWWRWWWSK",
                "KSWWRKRWWSK",
                "KSWWWRWWWSK",
                "KSSWWWWWSSK",
                ".KKSSSSSKK.",
                "...KKKKK..."
            )
        ) { ch ->
            when (ch) {
                'K' -> 0xFF18181B.toInt()
                'S' -> 0xFF64748B.toInt()
                'W' -> 0xFFF8FAFC.toInt()
                'R' -> 0xFFEF4444.toInt()
                else -> null
            }
        },
        6 to bakePixelGrid(
            arrayOf(
                "..KKKKKKK..",
                ".KSSSSSSSK.",
                "KSSCCCCCSSK",
                "KSCCWWWCCSK",
                "KSSCCCCCSSK",
                "KSDDDDDDDSK",
                "KBBBBBBBBBK",
                ".KKKKKKKKK."
            )
        ) { ch ->
            when (ch) {
                'K' -> 0xFF0F172A.toInt()
                'S' -> 0xFF94A3B8.toInt()
                'D' -> 0xFF475569.toInt()
                'C' -> 0xFF38BDF8.toInt()
                'B' -> 0xFF0284C7.toInt()
                'W' -> 0xFFE0F2FE.toInt()
                else -> null
            }
        },
        7 to bakePixelGrid(
            arrayOf(
                "K.........K",
                "KK..KKK..KK",
                "KRRKRRRKRRK",
                "KRRRYRYRRRK",
                ".KRRRRRRRK.",
                "..K.KRK.K..",
                ".....K....."
            )
        ) { ch ->
            when (ch) {
                'K' -> 0xFF28050A.toInt()
                'R' -> 0xFFDC2626.toInt()
                'Y' -> 0xFFFEF08A.toInt()
                else -> null
            }
        },
        8 to bakePixelGrid(
            arrayOf(
                "...KKKKK...",
                "..KPPPPPK..",
                ".KPWWLLLPK.",
                "KPWLLLLLLPK",
                "KPLKLLKLPPK",
                "KPPPPPPPPPK",
                ".KPPPPPPPK.",
                "..KK.K.KK.."
            )
        ) { ch ->
            when (ch) {
                'K' -> 0xFF2E1065.toInt()
                'P' -> 0xFF9333EA.toInt()
                'L' -> 0xFFD8B4FE.toInt()
                'W' -> 0xFFFFFFFF.toInt()
                else -> null
            }
        },
        9 to bakePixelGrid(
            arrayOf(
                "..KKKKKKK..",
                ".KGGGGGGGK.",
                "KGGYWWYGGGK",
                "KGGOYYOGGGK",
                ".KGGYYGGGK.",
                "..KGYYGK...",
                "..K.KK.K..."
            )
        ) { ch ->
            when (ch) {
                'K' -> 0xFF1C1917.toInt()
                'G' -> 0xFF78716C.toInt()
                'O' -> 0xFFF97316.toInt()
                'Y' -> 0xFFFACC15.toInt()
                'W' -> 0xFFFFFFFF.toInt()
                else -> null
            }
        },
        10 to bakePixelGrid(
            arrayOf(
                "...KKKKK...",
                ".KKDDDDDKK.",
                "KDDSSSSSDDK",
                "KDSRWWWRSDK",
                "KDDSSSSSDDK",
                ".KKDRRRDKK.",
                "...KKKKK..."
            )
        ) { ch ->
            when (ch) {
                'K' -> 0xFF111827.toInt()
                'D' -> 0xFF374151.toInt()
                'S' -> 0xFF9CA3AF.toInt()
                'R' -> 0xFFEF4444.toInt()
                'W' -> 0xFFFEF08A.toInt()
                else -> null
            }
        }
    )

    return PixelSpriteBank(
        playerBullets = pBullets,
        enemyBullets = eBullets,
        enemies = enemies
    )
}
