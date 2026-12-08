package com.br.money.utils

import com.google.gson.JsonDeserializationContext
import com.google.gson.JsonDeserializer
import com.google.gson.JsonElement
import com.google.gson.JsonPrimitive
import com.google.gson.JsonSerializationContext
import com.google.gson.JsonSerializer
import java.lang.reflect.Type
import java.time.LocalDate

class LocalDateDeserializer : JsonDeserializer<LocalDate>, JsonSerializer<LocalDate> {
    override fun deserialize(
        json: JsonElement,
        p1: Type?,
        p2: JsonDeserializationContext?
    ): LocalDate? {
        return LocalDate.parse(json.asString)
    }

    override fun serialize(
        src: LocalDate?,
        p1: Type?,
        p2: JsonSerializationContext?
    ): JsonElement {
        return JsonPrimitive(src?.toString())
    }
}