package com.jatm.callfilter.data

import androidx.room.TypeConverter
import com.jatm.callfilter.domain.RuleType

class Converters {
    @TypeConverter fun toRuleType(value: String): RuleType = RuleType.valueOf(value)
    @TypeConverter fun fromRuleType(value: RuleType): String = value.name
}
