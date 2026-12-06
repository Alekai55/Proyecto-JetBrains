# Círculo: essay

I'm Alejandro, a student of Multiplatform Application Development at Xtart, in Alcobendas, Spain. I started programming because I wanted to build my own apps.

My phone's contacts app is full of numbers that stopped working years ago. People move and change jobs, and the address book never finds out. Social networks know all of this, but they share it with everyone or with no one. I wanted something in between: a contacts app where each person keeps their own card up to date and decides what each circle can see.

That is Círculo. Your family might see your home address; your work circle sees your job; a new acquaintance only sees your name and photo. A person-level exception always wins; otherwise the most generous of their circles decides. Circles can be private or shared, with no admins: anyone can invite, nobody can expel. The News board tells you what changed in the lives of the people you care about.

Kotlin Multiplatform made this possible for one person. About 88 % of the code is common: the privacy rules in a pure `core` module, tested on Android and the iOS simulator; the Firebase data layer through GitLive; and the entire interface in Compose Multiplatform. Platform code is small: `expect`/`actual` functions for photos, the address book, sharing and location, plus Android Auto and a home-screen widget.

I also wanted the app to feel like an object, not a template. Every tab is drawn with Canvas as paper: a cork board, a ruled address book, a rotary dial and a Rolodex card.

Building Círculo taught me how a real project fits together, and that making an app is not easy. From here, I'd like to keep building apps for my own everyday use.

What if your contacts kept themselves up to date?
