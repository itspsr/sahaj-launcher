package com.itspsr.sahaj

/** Separate IDs keep all classic selections and backups stable. */
object Studio {
    data class Look(val id: Int, val name: String, val top: Int, val base: Int, val tint: Int,
                    val shape: Int, val clock: Int, val bar: Int, val motion: Int)
    val looks = listOf(
        Look(209, "Nocturne · Copper", 0x151622, 0x020204, 0xFFC393, 1, 1, 1, 0),
        Look(210, "Halo · Prism", 0x080B24, 0x170B2A, 0xA9C6FF, 0, 1, 2, 2),
        Look(211, "Dusk · Valley", 0x1D123A, 0x08051A, 0xFFAE82, 2, 0, 1, 1),
        Look(200, "Bloom · iOS", 0x20175F, 0xFA554B, 0xFFB8DB, 1, 1, 0, 2),
        Look(201, "Ink · AMOLED", 0, 0, 0xE5BB70, 0, 0, 2, 1),
        Look(202, "Porcelain · White", 0xE3EBFD, 0xFFFFFF, 0x4361AD, 2, 1, 2, 1),
        Look(203, "Summit · Mac", 0x122339, 0x142535, 0x91CCFC, 1, 1, 0, 2),
        Look(204, "Terminal · Linux", 0x081B1A, 0x051010, 0x57FBC0, 5, 0, 2, 0),
        Look(205, "Petal · Android", 0x183631, 0x3B6385, 0xB7ED9D, 0, 1, 1, 0),
        Look(206, "Orbit · Earth", 0, 0, 0x9CC9FF, 0, 1, 2, 1),
        Look(207, "Obsidian · Dark", 0x1C2236, 0x090A0D, 0xC7CAED, 3, 0, 2, 1),
        Look(208, "Tide · iOS", 0x151536, 0x196EA9, 0x6DE3FD, 2, 0, 1, 2)
    )
    fun find(id: Int) = looks.firstOrNull { it.id == id }
    val papers = looks.map {
        Data100.WallpaperDef(it.id, it.name, it.top or -0x1000000, it.base or -0x1000000,
            it.tint or -0x1000000, Data100.Pattern.PLAIN, false)
    }
    val themes = looks.map {
        Data100.ThemeDef(it.id, it.name, it.id, it.shape, listOf(5,0,3,4,1,7,8,6,0,0,4,3)[it.id - 200],
            Data100.readableAccent(it.tint or -0x1000000), it.id == 201)
    }
    val motions = listOf("Slide", "Fade", "Zoom", "Off")
    val panels = listOf("Normal", "Dark", "AMOLED", "White")
}
