package com.example.data.remote

import com.squareup.moshi.FromJson
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.JsonReader
import com.squareup.moshi.JsonWriter
import com.squareup.moshi.ToJson

@JsonClass(generateAdapter = true)
data class HadithBookEditionsDto(
    val name: String = "",
    val collection: List<HadithEditionItemDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class HadithEditionItemDto(
    val name: String = "",
    val book: String = "",
    val author: String = "",
    val language: String = "",
    @param:Json(name = "has_sections") val hasSections: Boolean = true,
    val direction: String = "",
    val source: String = "",
    val comments: String = "",
    val link: String = "",
    val linkmin: String = ""
)

@JsonClass(generateAdapter = true)
data class HadithInfoBookDto(
    val metadata: HadithMetadataDto? = null
)

@JsonClass(generateAdapter = true)
data class HadithEditionResponseDto(
    val metadata: HadithMetadataDto? = null,
    val hadiths: List<HadithEntryDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class HadithMetadataDto(
    val name: String = "",
    val section: Map<String, String>? = null,
    val sections: Map<String, String>? = null,
    @param:Json(name = "section_detail") val sectionDetail: Map<String, HadithSectionDetailDto>? = null,
    @param:Json(name = "section_details") val sectionDetails: Map<String, HadithSectionDetailDto>? = null
) {
    fun resolvedSections(): Map<String, String> =
        (sections ?: section).orEmpty()

    fun resolvedSectionDetails(): Map<String, HadithSectionDetailDto> =
        (sectionDetails ?: sectionDetail).orEmpty()
}

@JsonClass(generateAdapter = true)
data class HadithSectionDetailDto(
    @param:Json(name = "hadithnumber_first") val hadithnumberFirst: Double = 0.0,
    @param:Json(name = "hadithnumber_last") val hadithnumberLast: Double = 0.0,
    @param:Json(name = "arabicnumber_first") val arabicnumberFirst: Double = 0.0,
    @param:Json(name = "arabicnumber_last") val arabicnumberLast: Double = 0.0
)

data class HadithEntryDto(
    val hadithnumber: String = "",
    val arabicnumber: String = "",
    val text: String = "",
    val grades: List<HadithGradeDto> = emptyList(),
    val reference: HadithReferenceDto? = null
)

@JsonClass(generateAdapter = true)
data class HadithGradeDto(
    val name: String = "",
    val grade: String = ""
)

@JsonClass(generateAdapter = true)
data class HadithReferenceDto(
    val book: Int = 0,
    val hadith: Int = 0
)

class HadithEntryDtoAdapter {
    @FromJson
    fun fromJson(reader: JsonReader): HadithEntryDto {
        if (reader.peek() == JsonReader.Token.NULL) {
            reader.nextNull<Unit>()
            return HadithEntryDto()
        }
        var hadithnumber = ""
        var arabicnumber = ""
        var text = ""
        val grades = mutableListOf<HadithGradeDto>()
        var reference: HadithReferenceDto? = null

        reader.beginObject()
        while (reader.hasNext()) {
            when (reader.nextName()) {
                "hadithnumber" -> hadithnumber = readFlexibleString(reader)
                "arabicnumber" -> arabicnumber = readFlexibleString(reader)
                "text" -> text = readFlexibleString(reader)
                "grades" -> {
                    if (reader.peek() == JsonReader.Token.BEGIN_ARRAY) {
                        reader.beginArray()
                        while (reader.hasNext()) {
                            grades.add(readGrade(reader))
                        }
                        reader.endArray()
                    } else {
                        reader.skipValue()
                    }
                }
                "reference" -> {
                    reference = if (reader.peek() == JsonReader.Token.BEGIN_OBJECT) {
                        readReference(reader)
                    } else {
                        reader.skipValue()
                        null
                    }
                }
                else -> reader.skipValue()
            }
        }
        reader.endObject()

        return HadithEntryDto(
            hadithnumber = hadithnumber,
            arabicnumber = arabicnumber,
            text = text,
            grades = grades,
            reference = reference
        )
    }

    @ToJson
    fun toJson(writer: JsonWriter, value: HadithEntryDto) {
        writer.beginObject()
        writer.name("hadithnumber").value(value.hadithnumber)
        writer.name("arabicnumber").value(value.arabicnumber)
        writer.name("text").value(value.text)
        writer.name("grades").beginArray()
        value.grades.forEach { g ->
            writer.beginObject()
            writer.name("name").value(g.name)
            writer.name("grade").value(g.grade)
            writer.endObject()
        }
        writer.endArray()
        writer.name("reference")
        val ref = value.reference
        if (ref == null) {
            writer.nullValue()
        } else {
            writer.beginObject()
            writer.name("book").value(ref.book)
            writer.name("hadith").value(ref.hadith)
            writer.endObject()
        }
        writer.endObject()
    }

    private fun readFlexibleString(reader: JsonReader): String {
        return when (reader.peek()) {
            JsonReader.Token.STRING -> reader.nextString()
            JsonReader.Token.NUMBER -> {
                val raw = reader.nextString()
                if (raw.endsWith(".0")) raw.dropLast(2) else raw
            }
            JsonReader.Token.NULL -> {
                reader.nextNull<Unit>()
                ""
            }
            else -> {
                reader.skipValue()
                ""
            }
        }
    }

    private fun readGrade(reader: JsonReader): HadithGradeDto {
        if (reader.peek() != JsonReader.Token.BEGIN_OBJECT) {
            reader.skipValue()
            return HadithGradeDto()
        }
        var name = ""
        var grade = ""
        reader.beginObject()
        while (reader.hasNext()) {
            when (reader.nextName()) {
                "name" -> name = readFlexibleString(reader)
                "grade" -> grade = readFlexibleString(reader)
                else -> reader.skipValue()
            }
        }
        reader.endObject()
        return HadithGradeDto(name = name, grade = grade)
    }

    private fun readReference(reader: JsonReader): HadithReferenceDto {
        var book = 0
        var hadith = 0
        reader.beginObject()
        while (reader.hasNext()) {
            when (reader.nextName()) {
                "book" -> book = readIntOrZero(reader)
                "hadith" -> hadith = readIntOrZero(reader)
                else -> reader.skipValue()
            }
        }
        reader.endObject()
        return HadithReferenceDto(book = book, hadith = hadith)
    }

    private fun readIntOrZero(reader: JsonReader): Int {
        return when (reader.peek()) {
            JsonReader.Token.NUMBER -> reader.nextDouble().toInt()
            JsonReader.Token.STRING -> reader.nextString().toIntOrNull() ?: 0
            else -> {
                reader.skipValue()
                0
            }
        }
    }
}
