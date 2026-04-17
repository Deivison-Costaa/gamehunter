package com.dealhunter.app.core.network.mapper

import com.dealhunter.app.core.domain.model.GameDlc
import com.dealhunter.app.core.domain.model.SteamPackage
import com.dealhunter.app.core.network.dto.steam.SteamAppDetailsDataDto

object SteamStoreMapper {

    /** Returns all DLC appids for this game. */
    fun SteamAppDetailsDataDto.toDlcAppIds(): List<Int> = dlc

    /** Extrai os packageIds únicos dos package_groups do appdetails. */
    fun SteamAppDetailsDataDto.toPackageIds(): List<Int> =
        packageGroups
            .flatMap { it.subs }
            .map { it.packageid }
            .filter { it > 0 }
            .distinct()

    /** Maps a single DLC's appdetails data to a GameDlc domain object. */
    fun SteamAppDetailsDataDto.toDlc(): GameDlc = GameDlc(
        appId = steamAppId,
        name = name,
        headerImageUrl = headerImage,
    )
}
