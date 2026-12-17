# Orwell (NeoForge 1.21.1, только сервер)
1. Сборка: `gradlew build` (JDK 21) или GitHub Actions.
2. jar из build/libs положить в mods сервера.
3. Запустить, остановить, вписать webhook в config/orwell.properties, запустить снова.
commands=* записывает все команды (в том числе чужие пароли из /login).
