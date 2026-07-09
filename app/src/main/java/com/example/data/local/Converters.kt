package com.example.data.local

import androidx.room.TypeConverter
import com.example.data.model.ClubRank
import com.example.data.model.UserStatus

class Converters {
    @TypeConverter
    fun fromClubRank(value: ClubRank): String = value.name

    @TypeConverter
    fun toClubRank(value: String): ClubRank = ClubRank.valueOf(value)

    @TypeConverter
    fun fromUserStatus(value: UserStatus): String = value.name

    @TypeConverter
    fun toUserStatus(value: String): UserStatus = UserStatus.valueOf(value)
}
