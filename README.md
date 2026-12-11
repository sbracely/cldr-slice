# cldr-slice

将 CLDR 农历数据裁剪为 UTF-8 properties。

## 生成

需要 JDK 25、Maven 和解压到 `cldr\cldr-common-49` 的 CLDR 49：

```powershell
mvn compile dependency:copy-dependencies
java -cp ".\target\classes;.\target\dependency\*" io.github.sbracely.Main
```

可通过 `--cldr-dir <common目录>` 和 `--output <输出目录>` 指定路径。

## 输出

输出到 `properties`：

数据包含历法名称、公元、农历日、月份、闰月模板、节气、干支和生肖
