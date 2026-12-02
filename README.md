# cldr-slice

将 CLDR 农历数据裁剪为 UTF-8 properties，包含历法名称、月份、
闰月模板、二十四节气、六十干支和十二生肖。

## 运行

需要 JDK 25 和 Maven。将 CLDR 49 解压到 `cldr\cldr-common-49`，
在项目根目录运行，或在 IDEA 中运行 `io.github.sbracely.Main`：

```powershell
mvn compile dependency:copy-dependencies
java -cp ".\target\classes;.\target\dependency\*" io.github.sbracely.Main
```

可通过 `--cldr-dir <common目录>` 和 `--output <输出目录>` 指定路径。

## 输出与使用

默认输出到 `properties`：`chinese-calendar.properties` 及所有语言文件。
语言文件包含差异和必要的继承覆盖值；空文件用于阻止 JVM 默认语言回退。

将文件放入应用 classpath：

```java
ResourceBundle bundle = ResourceBundle.getBundle("chinese-calendar", Locale.CHINA);
String month = bundle.getString("month.1");
```

属性：`name`、`era.1`、`date.pattern.UMd`、`date.pattern.zodiacUMd`、
`date.pattern.sexagenaryDayUMd`、
`day.1`～`30`、`month.1`～`12`、
`month.leapPattern`、`solarTerm.1`～`24`、`sexagenary.1`～`60`、
`zodiac.1`～`12`。

`date.pattern.UMd` 是 CLDR 日期格式模式，不包含历法名称。中文中可在格式化结果前加
`name`，并将模式中的日使用 `day.*`，例如“农历乙未年正月初一”。
`day.*` 根据该语言农历 long 格式的编号配置生成：有指定编号系统时使用该系统，
否则使用该语言的默认数字系统。UMd 本身没有指定这些日名，这是一种自定义组合；
`day.*` 不包含日期字段的补零，使用时仍需处理模式中的字段宽度。
其他语言不能假定历法名称直接位于日期之前。

`date.pattern.zodiacUMd` 是应用使用的自定义模式：它从本地化 `UMd` 模式派生，
将干支年字段 `U` 替换为 `{zodiac}`。格式化前需将该 token 替换为对应生肖名称；
此 token 不是 CLDR 日期模式字段。

`date.pattern.sexagenaryDayUMd` 同样是自定义模式：它将 `UMd` 中的日字段替换为
`{sexagenaryDay}`，并保留该语言 `d` 格式中的文字。应用可将 token 替换为
`sexagenary.1`～`sexagenary.60` 中对应的日干支名称。
