package com.zghonnyk.domain.state

import com.zghonnyk.domain.PlantFacts
import com.zghonnyk.domain.PlantId
import java.time.Instant

data class Model(
    val state: PlantState,
    val pending: List<PendingDelete>,
    val refreshes: Int,
)

val INITIAL_MODEL = Model(PlantState.DBUninitialized, emptyList(), 0)
sealed interface Msg {
    data class Ui(val intent: PlantIntent) : Msg
    data class Plants(val facts: List<PlantFacts>) : Msg
    data class Matched(val ids: Set<PlantId>) : Msg
}

fun step(m: Model, msg: Msg, now: Instant): Pair<Model, Cmd> = when (msg) {
    is Msg.Plants -> m.copy(state = applyPlants(m.state, msg.facts)) to Cmd.None
    is Msg.Matched -> m.copy(
        state = (m.state as? PlantState.Overview)?.copy(matchedIds = msg.ids) ?: m.state
    ) to Cmd.None
    is Msg.Ui -> when (val i = msg.intent) {
        is PlantIntent.Overview.Deletion ->
            updateDeletions(m.pending, i, now.toEpochMilli()).let { m.copy(pending = it.pending) to it.cmd }
        else -> (m.state as? PlantState.Active)
            ?.let { update(it, i, now) }
            ?.let { m.copy(state = it.state) to it.cmd }
            ?: (m to Cmd.None)
    }
}