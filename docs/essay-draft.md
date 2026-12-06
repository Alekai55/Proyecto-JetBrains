# Círculo: essay draft (≈300 words)

My name is Alejandro and I study at the Xtart school in Alcobendas. I started programming because I wanted to create my own apps.

My phone's contacts app is full of numbers that stopped working years ago. People move, change jobs, get a dog, and the address book never finds out. Social networks know all of this, but they share it with everyone or with no one. I wanted something in between: a contacts app where each person keeps their own card up to date and decides what each circle of people can see.

That is Círculo. Your family might see your home address; your work circle sees your job and schedule; a new acquaintance only sees your name and photo. A person-level exception always wins; otherwise the most generous of their circles decides. Circles can be private or shared, with no admins. The News board tells you what changed in the lives of the people you care about.

Kotlin Multiplatform made this possible for one person. About 88 % of the code is common: the privacy rules in a pure `core` module, tested on Android and iOS; the Firebase data layer through GitLive; and the whole interface in Compose Multiplatform. Platform code is small: `expect`/`actual` functions for photos, the address book, sharing and location, plus Android extras such as an Android Auto calling app and a widget.

I also wanted the app to feel like an object, not a template. Every tab is drawn with Canvas as paper: a cork board for news, a ruled address book for contacts, a rotary dial for circles and a Rolodex card for yourself.

Building Círculo taught me how real projects work, and that making an app is anything but easy. I would like to keep building apps for personal use, starting with this one: what if your contacts kept themselves up to date?
