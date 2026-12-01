# New day command

Run the command from the project root, which must be named `aoc-<year>`. The first missing day from 1 to 25 is selected automatically; if all days exist, the command stops without changing them.

PowerShell:

```powershell
.\kotlin.bat do newDay
```

Command Prompt:

```bat
kotlin.bat do newDay
```

Unix shells:

```sh
./kotlin do newDay
```

The command copies `days/day00` to `days/dayNN` without changing template file names. In the copied `src/Solution.kt`, it replaces `<link>` with that day's canonical Advent of Code URL; all other source content is preserved. It refuses to overwrite an existing day and populates only the copied files under `testResources`.

When available, the first puzzle example and an unambiguous part-one example answer are downloaded from the year's puzzle page. The part-two expected answer is always left empty. Missing or uncertain resources are reported for manual completion.

If a `.session` file exists in the project root, its trimmed value is sent only as the session cookie for the personal input request. The session value is never included in diagnostics.
