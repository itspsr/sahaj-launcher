package com.itspsr.sahaj

internal enum class HomeBack { CLEAR, CLOSE, STAY }

internal object WindowPolicy {
    fun back(searching: Boolean, clean: Boolean, open: Boolean) = when {
        searching -> HomeBack.CLEAR
        clean && open -> HomeBack.CLOSE
        else -> HomeBack.STAY
    }

    fun twoColumns(width: Int, height: Int) = width >= 720 || width >= 600 && height < 540
    fun compact(height: Int) = height < 540
}
