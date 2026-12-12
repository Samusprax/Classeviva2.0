package com.samusprax.classeviva.api

import okhttp3.OkHttpClient
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.*
import java.net.CookieManager
import java.net.CookiePolicy

import okhttp3.logging.HttpLoggingInterceptor
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlinx.serialization.Serializable

val cookieManager = CookieManager().apply {
    setCookiePolicy(CookiePolicy.ACCEPT_ALL)
}




val logging = HttpLoggingInterceptor(
    object : HttpLoggingInterceptor.Logger {
        override fun log(message: String) {
            android.util.Log.d("HTTP", message)
        }
    }
).apply {
    level = HttpLoggingInterceptor.Level.HEADERS
    redactHeader("Cookie")
    redactHeader("Authorization")
}






val okHttpClient = OkHttpClient.Builder()
    .cookieJar(okhttp3.JavaNetCookieJar(cookieManager))

    .addInterceptor(logging)

    .addInterceptor { chain ->
        val request = chain.request()
        val referer = if (request.url.encodedPath.endsWith("/AuthApi4.php")) {
            "https://web.spaggiari.eu/home/app/default/login.php?target=atv&mode="
        } else {"https://web.spaggiari.eu/fe/fam/"}
        chain.proceed(
            request.newBuilder()
                .header("User-Agent","Mozilla/5.0 (Macintosh; Intel Mac OS X 15.8; rv:159.0) Gecko/20100101 Firefox/159.0")
                //.header("Host", "https://web.spaggiari.eu")
                .header("Accept", "application/json")
                .header("Accept-Language", "en-US,en;q=0.9")
                .header("Referer", referer)
                .build()
        )
    }
    .build()

val gson = GsonConverterFactory.create()

val authRetrofit = Retrofit.Builder()
    .baseUrl("https://web.spaggiari.eu/")
    .client(okHttpClient)
    .addConverterFactory(gson)
    .build()

val apiRetrofit = Retrofit.Builder()
    .baseUrl("https://web.spaggiari.eu/rest/w1/")
    .client(okHttpClient)
    .addConverterFactory(gson)
    .build()

val authApi = authRetrofit.create(AuthApi::class.java)
val classeVivaApi = apiRetrofit.create(ClasseVivaApi::class.java)

// data

data class WhoAmI(
    val id: String? = null,
    val account_type: String? = null,
    val sede_codice: String? = null,
    val anno_scol: String? = null,
    val cognome: String? = null,
    val nome: String? = null,
    val classe_ident: String? = null,
    val classe_desc: String? = null,
    val data_nascita: String? = null,
    val codice_fisc: String? = null,
    val email: String? = null,
    val schoolpass: String? = null,
)

data class AgendaResponse(
    val agenda: List<Agenda> = emptyList()
)

data class Agenda(
    val evtId: Int? = null,
    val evtCode: String? = null,
    val evtDatetimeBegin: String? = null,
    val evtDatetimeEnd: String? = null,
    val isFullDay: Boolean? = null,
    val notes: String? = null,
    val authorName: String? = null,
    val classDesc: String? = null,
    val subjectId: Int? = null,
    val subjectDesc: String? = null,
    val homeworkId: Int? = null
)


data class GradeResponse(
    val grades: List<Grade> = emptyList()
)

data class Grade(
    val subjectId: Int? = null,
    val subjectCode: String? = null,
    val subjectDesc: String? = null,
    val evtId: Int? = null,
    val evtCode: String? = null,
    val evtDate: String? = null,
    val decimalValue: Double? = null,
    val displayValue: String? = null,
    val displayPos: Int? = null,
    val notesForFamily: String? = null,
    val color: String? = null,
    val canceled: Boolean? = null,
    val underlined: Boolean? = null,
    val periodPos: Int? = null,
    val periodDesc: String? = null,
    val periodLabel: String? = null,
    val componentPos: Int? = null,
    val componentDesc: String? = null,
    val weightFactor: Int? = null,
    val noAverage: Boolean? = null,
    val teacherName: String? = null,
    val evtPosition: String? = null
)

data class HomeworkResponse(
    val items: List<HomeworkItem> = emptyList()
)

data class HomeworkItem(
    val evtId: Int? = null,
    val evtCode: String? = null,
    val homeworkDesc: String? = null,
    val teacherName: String? = null,
    val assignmentDate: String? = null,
    val expiryDate: String? = null,
    val subjectId: Int? = null,
    val subjectDesc: String? = null
)

@Serializable
data class NotesResponse(
    val NTTE: List<RawNote> = emptyList(),
    val NTCL: List<RawNote> = emptyList(),
    val NTWN: List<RawNote> = emptyList(),
    val NTST: List<RawNote> = emptyList()
)

@Serializable
data class RawNote(
    val evtId: Int? = null,
    val evtText: String? = null,
    val evtDate: String? = null,
    val authorName: String? = null,
    val readStatus: Boolean? = null
)

enum class NoteCategory(val label: String) {
    NTTE("Annotazione"),
    NTCL("Nota di classe"),
    NTWN("Richiamo"),
    NTST("Nota disciplinare")
}

data class Notes(
    val evtId: Int?,
    val evtText: String?,
    val evtDate: String?,
    val authorName: String?,
    val readStatus: Boolean?,
    val category: NoteCategory
)

fun NotesResponse.toSortedNotes(): List<Notes> =
    listOf(
        NTTE to NoteCategory.NTTE,
        NTCL to NoteCategory.NTCL,
        NTWN to NoteCategory.NTWN,
        NTST to NoteCategory.NTST
    )
        .flatMap { (notes, category) ->
            notes.map { it.toSchoolNote(category) }
        }
        .sortedWith(
            compareByDescending<Notes> { it.evtDate.orEmpty() }
                .thenByDescending { it.evtId ?: 0 }
        )

private fun RawNote.toSchoolNote(category: NoteCategory) = Notes(
    evtId = evtId,
    evtText = evtText,
    evtDate = evtDate,
    authorName = authorName,
    readStatus = readStatus,
    category = category
)


// interfaccie

interface ClasseVivaApi {

    @GET("students/{studentId}/notes/all/")
    suspend fun note(
        @Path("studentId") studentId: String
    ): Response<NotesResponse>

    @GET("misc/whoami")
    suspend fun whoAmI(): Response<WhoAmI>

    @GET("students/{studentId}/agendav2/all/{dateFrom}/{dateTo}")
    suspend fun agenda(
        @Path("studentId") studentId: String,
        @Path("dateFrom") dateFrom: String,
        @Path("dateTo") dateTo: String
    ): Response<AgendaResponse>

    @GET("students/{studentId}/grades26")
    suspend fun grades(
        @Path("studentId") studentId: String
    ): Response<GradeResponse>

    @GET("students/{studentId}/homeworks/index")
    suspend fun homeworks(
        @Path("studentId") studentId: String
    ): Response<HomeworkResponse>
}


// funzioni

suspend fun notes(studentId: String): NotesResponse {
    val response = classeVivaApi.note(studentId)

    if (!response.isSuccessful) {
        throw Exception("Notes request failed: HTTP ${response.code()}")
    }

    return response.body()
        ?: throw Exception("Notes request returned an empty response")
}

suspend fun whoAmI(): WhoAmI {
    val response = classeVivaApi.whoAmI()

    if (!response.isSuccessful) {
        throw Exception("whoAmI request failed: HTTP ${response.code()}")
    }

    val result = response.body()
        ?: throw Exception("whoAmI returned an empty response")

    return result
}

suspend fun agenda(
    studentId: String,
    dateFrom: String,
    dateTo: String
): List<Agenda> {
    val agendaResponse = classeVivaApi.agenda(studentId, dateFrom, dateTo)

    if (!agendaResponse.isSuccessful) {
        throw Exception("Agenda request failed: HTTP ${agendaResponse.code()}")
    }

    val homeworkResponse = classeVivaApi.homeworks(studentId)

    if (!homeworkResponse.isSuccessful) {
        throw Exception("Homeworks request failed: HTTP ${homeworkResponse.code()}")
    }

    val agendaEvents = agendaResponse.body()?.agenda
        ?: throw Exception("Agenda request returned an empty response")

    val homeworkEvents = homeworkResponse.body()?.items.orEmpty().map { homework ->
        Agenda(
            evtId = homework.evtId,
            evtCode = homework.evtCode,
            evtDatetimeBegin = homework.expiryDate,
            notes = homework.homeworkDesc,
            authorName = homework.teacherName,
            subjectId = homework.subjectId,
            subjectDesc = homework.subjectDesc
        )
    }

    // Avoid duplicate entries if the same event appears in both responses.
    return (agendaEvents + homeworkEvents)
        .distinctBy { it.evtId }
}


suspend fun grades(studentId: String): List<Grade> {
    val response = classeVivaApi.grades(studentId)

    if (!response.isSuccessful) {
        throw Exception("Grades request failed: HTTP ${response.code()}")
    }

    val result = response.body()?.grades
        ?: throw Exception("Grades request returned an empty response")

    return result
}