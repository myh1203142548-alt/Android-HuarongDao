package com.huarongdao.app.model

object LevelCatalog {
    private fun cao(col: Int, row: Int) = Piece("caocao", "曹操", PieceType.CAO_CAO, col, row)
    private fun guan(col: Int, row: Int) = Piece("guanyu", "关羽", PieceType.HORIZONTAL, col, row)
    private fun h(id: String, label: String, col: Int, row: Int) =
        Piece(id, label, PieceType.HORIZONTAL, col, row)
    private fun v(id: String, label: String, col: Int, row: Int) =
        Piece(id, label, PieceType.VERTICAL, col, row)
    private fun s(id: String, col: Int, row: Int) =
        Piece(id, "卒", PieceType.SOLDIER, col, row)

    val levels: List<LevelDefinition> = listOf(
        // ==================== 初窥门径 (BEGINNER) ====================
        LevelDefinition(
            id = 1,
            name = "初出茅庐",
            tier = DifficultyTier.BEGINNER,
            description = "少兵简阵，熟悉滑块走法，助曹操出华容道。",
            optimalSteps = 9,
            pieces = listOf(
                v("zf", "张飞", 0, 0),
                cao(1, 0),
                v("zy", "赵云", 3, 0),
                guan(1, 2),
                s("s1", 0, 3),
                s("s2", 3, 3),
                s("s3", 0, 4),
                s("s4", 3, 4)
            )
        ),
        LevelDefinition(
            id = 2,
            name = "声东击西",
            tier = DifficultyTier.BEGINNER,
            description = "曹操偏据西北，中路留有回旋余地，先移小卒再出南门。",
            optimalSteps = 13,
            pieces = listOf(
                cao(0, 0),
                v("zf", "张飞", 2, 0),
                v("zy", "赵云", 3, 0),
                guan(0, 2),
                v("mc", "马超", 2, 2),
                s("s1", 3, 2),
                s("s2", 0, 3),
                s("s3", 1, 3),
                s("s4", 3, 3)
            )
        ),
        LevelDefinition(
            id = 3,
            name = "牛刀小试",
            tier = DifficultyTier.BEGINNER,
            description = "四将分列左右，底部空出通道，初尝调度之趣。",
            optimalSteps = 15,
            pieces = listOf(
                v("zf", "张飞", 0, 0),
                cao(1, 0),
                v("zy", "赵云", 3, 0),
                v("mc", "马超", 0, 2),
                guan(1, 2),
                v("hz", "黄忠", 3, 2),
                s("s1", 1, 3),
                s("s2", 2, 3)
            )
        ),
        LevelDefinition(
            id = 4,
            name = "比翼横空",
            tier = DifficultyTier.BEGINNER,
            description = "曹操偏据东北，双横并峙西北，须借下盘空位反转大局。",
            optimalSteps = 23,
            pieces = listOf(
                guan(0, 0),
                cao(2, 0),
                h("mc", "马超", 0, 1),
                v("zf", "张飞", 0, 2),
                v("zy", "赵云", 1, 2),
                h("hz", "黄忠", 2, 2),
                s("s1", 2, 3),
                s("s2", 3, 3),
                s("s3", 0, 4),
                s("s4", 3, 4)
            )
        ),
        LevelDefinition(
            id = 5,
            name = "捷足先登",
            tier = DifficultyTier.BEGINNER,
            description = "经典入门名局，四卒拱卫上方，中路纵横交错。",
            optimalSteps = 34,
            pieces = listOf(
                s("s1", 0, 0),
                cao(1, 0),
                s("s2", 3, 0),
                s("s3", 0, 1),
                s("s4", 3, 1),
                v("zf", "张飞", 0, 2),
                guan(1, 2),
                v("zy", "赵云", 3, 2),
                v("mc", "马超", 1, 3),
                v("hz", "黄忠", 2, 3)
            )
        ),
        LevelDefinition(
            id = 6,
            name = "近在咫尺",
            tier = DifficultyTier.BEGINNER,
            description = "曹操已抵底线却被双横将死死挡住，反需绕行方能脱险！",
            optimalSteps = 39,
            pieces = listOf(
                s("s1", 0, 0),
                v("zf", "张飞", 1, 0),
                v("zy", "赵云", 2, 0),
                s("s2", 3, 0),
                s("s3", 0, 1),
                s("s4", 3, 1),
                guan(1, 2),
                cao(0, 3),
                h("mc", "马超", 2, 3),
                h("hz", "黄忠", 2, 4)
            )
        ),

        // ==================== 小试牛刀 (INTERMEDIATE) ====================
        LevelDefinition(
            id = 7,
            name = "雨声淅沥",
            tier = DifficultyTier.INTERMEDIATE,
            description = "纵横交错如细雨织网，借东北双卒位逐步转圜。",
            optimalSteps = 40,
            pieces = listOf(
                v("zf", "张飞", 0, 0),
                cao(1, 0),
                s("s1", 3, 0),
                s("s2", 3, 1),
                guan(0, 2),
                v("mc", "马超", 2, 2),
                v("zy", "赵云", 3, 2),
                s("s3", 0, 3),
                v("hz", "黄忠", 1, 3),
                s("s4", 0, 4)
            )
        ),
        LevelDefinition(
            id = 8,
            name = "左右布兵",
            tier = DifficultyTier.INTERMEDIATE,
            description = "四将并立如屏风，关羽偏守左下，每一步都须算准。",
            optimalSteps = 53,
            pieces = listOf(
                s("s1", 0, 0),
                cao(1, 0),
                s("s2", 3, 0),
                s("s3", 0, 1),
                s("s4", 3, 1),
                v("zf", "张飞", 0, 2),
                v("mc", "马超", 1, 2),
                v("hz", "黄忠", 2, 2),
                v("zy", "赵云", 3, 2),
                guan(0, 4)
            )
        ),
        LevelDefinition(
            id = 9,
            name = "兵临城下",
            tier = DifficultyTier.INTERMEDIATE,
            description = "四员猛将列阵中宫，关羽独守出口，格局严谨。",
            optimalSteps = 54,
            pieces = listOf(
                s("s1", 0, 0),
                cao(1, 0),
                s("s2", 3, 0),
                s("s3", 0, 1),
                s("s4", 3, 1),
                v("zf", "张飞", 0, 2),
                v("mc", "马超", 1, 2),
                v("hz", "黄忠", 2, 2),
                v("zy", "赵云", 3, 2),
                guan(1, 4)
            )
        ),
        LevelDefinition(
            id = 10,
            name = "一路顺风",
            tier = DifficultyTier.INTERMEDIATE,
            description = "经典非对称布局，东北小卒开道后方显迂回妙手。",
            optimalSteps = 55,
            pieces = listOf(
                v("zf", "张飞", 0, 0),
                cao(1, 0),
                s("s1", 3, 0),
                s("s2", 3, 1),
                v("mc", "马超", 0, 2),
                guan(1, 2),
                v("zy", "赵云", 3, 2),
                v("hz", "黄忠", 1, 3),
                s("s3", 2, 3),
                s("s4", 2, 4)
            )
        ),
        LevelDefinition(
            id = 11,
            name = "一路进军",
            tier = DifficultyTier.INTERMEDIATE,
            description = "东侧四卒排成纵列，西侧猛将林立，突破口隐于右翼。",
            optimalSteps = 57,
            pieces = listOf(
                v("zf", "张飞", 0, 0),
                cao(1, 0),
                s("s1", 3, 0),
                s("s2", 3, 1),
                v("mc", "马超", 0, 2),
                v("hz", "黄忠", 1, 2),
                v("zy", "赵云", 2, 2),
                s("s3", 3, 2),
                s("s4", 3, 3),
                guan(0, 4)
            )
        ),
        LevelDefinition(
            id = 12,
            name = "齐头并进",
            tier = DifficultyTier.INTERMEDIATE,
            description = "四名小卒一字横排拦路，须逐个破开方能南下。",
            optimalSteps = 60,
            pieces = listOf(
                v("zf", "张飞", 0, 0),
                cao(1, 0),
                v("zy", "赵云", 3, 0),
                s("s1", 0, 2),
                s("s2", 1, 2),
                s("s3", 2, 2),
                s("s4", 3, 2),
                v("mc", "马超", 0, 3),
                guan(1, 3),
                v("hz", "黄忠", 3, 3)
            )
        ),

        // ==================== 运筹帷幄 (ADVANCED) ====================
        LevelDefinition(
            id = 13,
            name = "将拥曹营",
            tier = DifficultyTier.ADVANCED,
            description = "双横交叠护翼，下盘四卒错落，需反复借位周旋。",
            optimalSteps = 62,
            pieces = listOf(
                s("s1", 0, 0),
                cao(1, 0),
                s("s2", 3, 0),
                s("s3", 0, 1),
                s("s4", 3, 1),
                v("zf", "张飞", 0, 2),
                guan(1, 2),
                v("zy", "赵云", 3, 2),
                h("mc", "马超", 1, 3),
                h("hz", "黄忠", 1, 4)
            )
        ),
        LevelDefinition(
            id = 14,
            name = "桃花园中",
            tier = DifficultyTier.ADVANCED,
            description = "双卒分置四角，二将居于腹地，讲究腾挪先后。",
            optimalSteps = 70,
            pieces = listOf(
                s("s1", 0, 0),
                cao(1, 0),
                s("s2", 3, 0),
                v("zf", "张飞", 0, 1),
                v("zy", "赵云", 3, 1),
                v("mc", "马超", 1, 2),
                v("hz", "黄忠", 2, 2),
                s("s3", 0, 3),
                s("s4", 3, 3),
                guan(1, 4)
            )
        ),
        LevelDefinition(
            id = 15,
            name = "夹道藏兵",
            tier = DifficultyTier.ADVANCED,
            description = "双卒紧护关羽，中腹窄道难行，须善用两翼腾挪。",
            optimalSteps = 70,
            pieces = listOf(
                v("zf", "张飞", 0, 0),
                cao(1, 0),
                v("zy", "赵云", 3, 0),
                s("s1", 0, 2),
                guan(1, 2),
                s("s2", 3, 2),
                v("mc", "马超", 0, 3),
                s("s3", 1, 3),
                s("s4", 2, 3),
                v("hz", "黄忠", 3, 3)
            )
        ),
        LevelDefinition(
            id = 16,
            name = "兵分三路",
            tier = DifficultyTier.ADVANCED,
            description = "蜀将分守三路要冲，须顺势拆解两翼包围。",
            optimalSteps = 72,
            pieces = listOf(
                s("s1", 0, 0),
                cao(1, 0),
                s("s2", 3, 0),
                v("zf", "张飞", 0, 1),
                v("zy", "赵云", 3, 1),
                guan(1, 2),
                v("mc", "马超", 0, 3),
                s("s3", 1, 3),
                s("s4", 2, 3),
                v("hz", "黄忠", 3, 3)
            )
        ),
        LevelDefinition(
            id = 17,
            name = "守口如瓶",
            tier = DifficultyTier.ADVANCED,
            description = "两翼虚空却中路紧闭，必须诱敌回撤方能破局。",
            optimalSteps = 74,
            pieces = listOf(
                v("zf", "张飞", 0, 0),
                cao(1, 0),
                v("zy", "赵云", 3, 0),
                guan(1, 2),
                s("s1", 0, 3),
                v("mc", "马超", 1, 3),
                v("hz", "黄忠", 2, 3),
                s("s2", 3, 3),
                s("s3", 0, 4),
                s("s4", 3, 4)
            )
        ),
        LevelDefinition(
            id = 18,
            name = "过关斩将",
            tier = DifficultyTier.ADVANCED,
            description = "东翼虚实相生，借边路小卒逐一撬开中腹防线。",
            optimalSteps = 77,
            pieces = listOf(
                v("zf", "张飞", 0, 0),
                cao(1, 0),
                v("zy", "赵云", 3, 0),
                v("mc", "马超", 0, 2),
                guan(1, 2),
                s("s1", 3, 2),
                s("s2", 1, 3),
                s("s3", 2, 3),
                v("hz", "黄忠", 3, 3),
                s("s4", 0, 4)
            )
        ),

        // ==================== 登峰造极 (MASTER) ====================
        LevelDefinition(
            id = 19,
            name = "横刀立马",
            tier = DifficultyTier.MASTER,
            description = "华容道千古第一名局！关羽横刀当关，四将分镇两翼，经典八十一步。",
            optimalSteps = 81,
            pieces = listOf(
                v("zf", "张飞", 0, 0),
                cao(1, 0),
                v("zy", "赵云", 3, 0),
                v("mc", "马超", 0, 2),
                guan(1, 2),
                v("hz", "黄忠", 3, 2),
                s("s1", 1, 3),
                s("s2", 2, 3),
                s("s3", 0, 4),
                s("s4", 3, 4)
            )
        ),
        LevelDefinition(
            id = 20,
            name = "插翅难飞",
            tier = DifficultyTier.MASTER,
            description = "双横梁封死腰眼，左右难通，考验耐心与远见。",
            optimalSteps = 82,
            pieces = listOf(
                v("zf", "张飞", 0, 0),
                cao(1, 0),
                s("s1", 3, 0),
                s("s2", 3, 1),
                guan(0, 2),
                h("mc", "马超", 2, 2),
                s("s3", 0, 3),
                h("hz", "黄忠", 1, 3),
                v("zy", "赵云", 3, 3),
                s("s4", 0, 4)
            )
        ),
        LevelDefinition(
            id = 21,
            name = "三军联防",
            tier = DifficultyTier.MASTER,
            description = "三横列于下盘形成连环锁，唯巧借纵将方能破关。",
            optimalSteps = 99,
            pieces = listOf(
                s("s1", 0, 0),
                cao(1, 0),
                s("s2", 3, 0),
                v("zf", "张飞", 0, 1),
                v("zy", "赵云", 3, 1),
                guan(1, 2),
                h("mc", "马超", 0, 3),
                h("hz", "黄忠", 2, 3),
                s("s3", 0, 4),
                s("s4", 3, 4)
            )
        ),
        LevelDefinition(
            id = 22,
            name = "水泄不通",
            tier = DifficultyTier.MASTER,
            description = "三横阻隔中下盘，看似无路可走，实则暗藏玄机。",
            optimalSteps = 100,
            pieces = listOf(
                v("zf", "张飞", 0, 0),
                cao(1, 0),
                v("zy", "赵云", 3, 0),
                guan(0, 2),
                h("mc", "马超", 2, 2),
                h("hz", "黄忠", 0, 3),
                s("s1", 2, 3),
                s("s2", 3, 3),
                s("s3", 0, 4),
                s("s4", 3, 4)
            )
        ),
        LevelDefinition(
            id = 23,
            name = "层层设防",
            tier = DifficultyTier.MASTER,
            description = "三道横梁重重封锁，需借由边翼空隙逐层换位。",
            optimalSteps = 102,
            pieces = listOf(
                v("zf", "张飞", 0, 0),
                cao(1, 0),
                v("zy", "赵云", 3, 0),
                s("s1", 0, 2),
                guan(1, 2),
                s("s2", 3, 2),
                s("s3", 0, 3),
                h("mc", "马超", 1, 3),
                s("s4", 3, 3),
                h("hz", "黄忠", 1, 4)
            )
        ),
        LevelDefinition(
            id = 24,
            name = "小燕归巢",
            tier = DifficultyTier.MASTER,
            description = "传世极难名局，百步之外方见出路，智者终极试炼。",
            optimalSteps = 103,
            pieces = listOf(
                v("zf", "张飞", 0, 0),
                cao(1, 0),
                v("zy", "赵云", 3, 0),
                guan(0, 2),
                h("mc", "马超", 2, 2),
                s("s1", 0, 3),
                h("hz", "黄忠", 1, 3),
                s("s2", 3, 3),
                s("s3", 0, 4),
                s("s4", 3, 4)
            )
        )
    )

    fun getById(id: Int): LevelDefinition = levels.firstOrNull { it.id == id } ?: levels.first()
}
