# Círculo: essay draft (≈300 words)

My phone's contacts app is full of numbers that stopped working years ago. People move, change jobs, get a dog, and the address book never finds out. Social networks know all of this, but they share it with everyone or with no one. I wanted something in between: a contacts app where each person keeps their own card up to date, and decides what each circle of people can see.

That is Círculo. Your family might see your home address and your partner's name; your work circle sees your job and schedule; a new acquaintance only sees your name and photo. When a contact has a person-level exception, it wins; otherwise the most generous of their circles decides. Circles can be private, a way to organise your own people, or shared, with no admins: anyone can invite, nobody can expel. The News board then tells you what changed in the lives of the people you care about, instead of what an algorithm wants you to watch.

Kotlin Multiplatform made this possible for one person in a short time. About 88 % of the code is common: the privacy resolver and circle rules in a pure `core` module, tested on Android and the iOS simulator; the Firebase data layer through GitLive; and the entire interface in Compose Multiplatform. Platform code is small and honest: `expect`/`actual` functions for the photo picker, the address book, the share sheet and one-shot location, plus Android-only extras such as an Android Auto calling app and a home-screen widget.

I also wanted the app to feel like an object, not a template. Every tab is drawn with Canvas as a piece of paper: a cork board for news, a ruled address book for contacts, a rotary dial for circles and a Rolodex card for yourself, in light and dark.

Círculo is my answer to a simple question: what if your contacts kept themselves up to date?
