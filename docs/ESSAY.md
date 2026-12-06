# Car Check: essay

I'm Alejandro, a student of Multiplatform Application Development at Xtart, in Alcobendas, Spain. I started programming because I wanted to build my own apps.

This one started at the petrol station. I drive an old Daewoo Lacetti, and I never knew how much it really used or how much I spent on it each month. Receipts got lost in the glovebox. Car Check is my answer: log a refuel in under twenty seconds and the app does the maths. It measures real consumption between two full tanks, adding any partial refuels in between, and shows the average price, the cost per kilometre and what each month costs. Washes have their own log, so I know how long the car has been dirty.

The home screen is a fuel gauge: the needle shows this month's spending against my monthly average. A bar chart turns red on the tanks that used more than usual. In the car, Android Auto shows the same figures, and two taps log "I washed the car" without touching the phone.

Kotlin Multiplatform made it possible for one student to ship on Android, iOS, desktop and Android Auto at once. About 80 % of all the code, and the entire interface, lives in `shared/`: statistics, validation, the JSON storage, the backup format and every Compose Multiplatform screen in English and Spanish. Each platform adds only a few `actual` functions for files, the share sheet and the clipboard. The same tests run on the JVM, Android and the iOS simulator. Data never leaves the device, and backups stay compatible with the web version I wrote first.

Building it taught me to separate logic from screens, and that the best apps are the ones you use every day.
