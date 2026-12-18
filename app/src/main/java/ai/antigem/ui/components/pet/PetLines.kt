package ai.antigem.ui.components.pet

// Standalone replacement for the host app's localized strings; not a change to simulation or art.
internal class PetLines(private val displayName: String) {
    fun name() = displayName
    fun hello() = "Hi! 👋"
    fun tap() = listOf("Boop!", "Wheee!", "Hi there!").random()
    fun grab() = "Where are we going?"
    fun fling() = "Woohoo!"
    fun ouch() = "Bonk!"
    fun dizzy() = "The room is spinning…"
    fun angry() = "Hey! Stop poking!"
    fun wake() = "Wha… oh, hi!"
    fun done() = "Done! ✨"
    fun dance() = "Let's dance!"
    fun nap() = "Nap time…"
    fun bye() = "Bye-bye!"
    fun eat() = "Yum!"
    fun special() = "Ta-da!"
    fun special2() = if(displayName=="Lotl") "Splash!" else "Boo! ✨"
    fun work() = "Thinking…"
    companion object { val EMPTY get() = PetLines("Gemmy") }
}
