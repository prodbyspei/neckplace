package com.neckplace.core.model

import kotlinx.coroutines.flow.Flow

interface AuthRepository {
    val currentUser: Flow<UserProfile?>
    suspend fun signInWithGoogle(idToken: String): NecklaceResult<UserProfile>
    suspend fun updateProfile(displayName: String, photoUrl: String? = null): NecklaceResult<UserProfile>
    suspend fun updateMood(mood: Mood): NecklaceResult<Unit>
    suspend fun signOut()
    suspend fun deleteAccount(releaseNecklaces: Boolean): NecklaceResult<Unit>
}

interface NfcTagRepository {
    suspend fun processScan(
        payload: NecklaceTagPayload,
        source: ScanSource,
    ): NecklaceResult<ScanOutcome>

    suspend fun verifyAndClaim(
        payload: NecklaceTagPayload,
        nickname: String? = null,
        activationCode: String? = null,
    ): NecklaceResult<ClaimResult>
}

interface NecklaceRepository {
    fun observeMyNecklaces(ownerUid: String): Flow<List<Necklace>>
    suspend fun updateNecklacePreferences(
        serialNo: String,
        nickname: String?,
        lostModeEnabled: Boolean,
        lostMessage: String?,
    ): NecklaceResult<Unit>
}

interface CoupleRepository {
    fun observeActiveCouple(coupleId: String): Flow<Couple?>
    fun observePartnerProfile(partnerUid: String): Flow<UserProfile?>
    suspend fun createInvite(): NecklaceResult<InviteDetails>
    suspend fun pairByInviteCode(inviteCode: String): NecklaceResult<Couple>
    suspend fun pairByNecklaceGroup(payload: NecklaceTagPayload): NecklaceResult<Couple>
    suspend fun updateCouplePreferences(
        coupleId: String,
        sharedTheme: SharedTheme,
        anniversaryDateEpochMillis: Long? = null,
        firstMetDateEpochMillis: Long? = null,
    ): NecklaceResult<Unit>

    suspend fun archiveCouple(coupleId: String): NecklaceResult<Unit>
}

interface MomentsRepository {
    fun observePulses(coupleId: String): Flow<List<PulseEvent>>
    suspend fun sendPulse(coupleId: String, type: PulseType): NecklaceResult<PulseEvent>
    suspend fun markPulseRead(coupleId: String, pulseId: String): NecklaceResult<Unit>

    fun observeNotes(coupleId: String): Flow<List<SecretNote>>
    suspend fun createNote(
        coupleId: String,
        title: String?,
        body: String,
        mediaType: NoteMediaType,
        mediaUrl: String?,
        requireNfcReveal: Boolean,
    ): NecklaceResult<SecretNote>

    suspend fun markNoteOpened(coupleId: String, noteId: String): NecklaceResult<Unit>

    fun observeCapsules(coupleId: String): Flow<List<TimeCapsule>>
    fun observeTimeline(coupleId: String): Flow<List<TimelineMemory>>
    fun observeWishes(coupleId: String): Flow<List<WishItem>>
    suspend fun toggleWishCompleted(coupleId: String, wishId: String, completed: Boolean): NecklaceResult<Unit>
    suspend fun submitDailyAnswer(coupleId: String, questionId: String, answer: String): NecklaceResult<DailyAnswer>
    suspend fun getPartnerDailyAnswer(
        coupleId: String,
        questionId: String,
        partnerUid: String,
    ): NecklaceResult<DailyAnswer?>
}
