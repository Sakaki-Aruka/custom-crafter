---
title: ValidationResult
---

## ValidationResult とは

`ValidationResult` はバリデーションの結果を表すインターフェースです。
`CRecipe.validate()` や `CustomCrafterAPI.registerRecipe()` といったライブラリの検証系の関数が返します。

これらの関数は、値を検査する過程で発見した問題を例外のリストとして `ValidationResult` の `reasons` に持たせます。


これらの関数は不正な値を見つけても例外をスローしません。
代わりに、見つけた問題(例外)を `ValidationResult` に集約して返します。
利用時は戻り値を確認してください。

:::caution
戻り値を無視すると不正であっても何も起きません。
`registerRecipe()` などは不正な場合に何も登録せず `Invalid` を返します。
:::

---

## 型の構成

| 型 | 概要 |
|----|------|
| `ValidationResult.Valid` | 問題が見つからなかったことを示す `object` (シングルトン) |
| `ValidationResult.Invalid` | 1 件以上の問題が見つかったことを示す。 |

共通のメンバーは次のとおりです。

| メンバー | 型 | 概要 |
|----------|----|------|
| `isValid` | `Boolean` | 問題が見つからなければ `true` |
| `reasons` | `List<Exception>` | 見つかった問題 1 件につき 1 要素。`Valid` の場合は空。変更不可 |
| `messages()` | `List<String>` | `reasons` の各 `message` を同じ順で返す。メッセージを持たない要素は空文字 |
| `ifInvalid(action)` | `Unit` | `Invalid` のときだけ `action` を実行する |
| `throwIfInvalid()` | `Unit` | `Invalid` のとき例外をスローする|

- `reasons` には見つかったすべての問題が入ります。
- 例外は **スローされず** 理由を表す値として格納されます。
- `Invalid` の `reasons` は空にできません。空の場合は `IllegalArgumentException` になります。

---

## 検証結果を返す関数

| 関数 | 検証する対象 |
|------|--------------|
| `CMatter.validate()` | `CMatter` の設定 (`amount` など) |
| `CRecipe.validate()` | `CRecipe` の設定 (`items`、各 `CMatter` など) |
| `GroupRecipe.Context.validateGroups()` | グループの定義 |
| `ShapelessGroupRecipe.validateGroups()` | 不定形版グループの定義 |
| `CraftUIDesigner.Baked.validate()` | クラフト画面の設計 |
| `AllCandidateUIDesigner.Baked.validate()` | 全候補画面の設計 |
| `CustomCrafterAPI.registerRecipe()` | 登録しようとしたすべてのレシピ。1 件でも不正なら何も登録しない |
| `CustomCrafterAPI.setCraftUIDesigner()` | 設定しようとしたデザイナーを対象とし、不正なら変更しない |
| `CustomCrafterAPI.setAllCandidateUIDesigner()` | 設定しようとしたデザイナーを対象とし、不正なら変更しない |

---

## 結果を読む

### Kotlin

```kotlin
import io.github.sakaki_aruka.customcrafter.util.ValidationResult

val result: ValidationResult = CustomCrafterAPI.registerRecipe(listOf(recipe))
if (!result.isValid) {
    result.messages().forEach { logger.warning(it) }
    return
}
```

`when` で分岐することもできます。

```kotlin
when (val result: ValidationResult = recipe.validate()) {
    is ValidationResult.Valid -> println("OK")
    is ValidationResult.Invalid -> result.reasons.forEach { println(it) }
}
```

### Java

`ifInvalid()` は `Consumer` を受け取ります。

```java
ValidationResult result = CustomCrafterAPI.INSTANCE.registerRecipe(List.of(recipe));
result.ifInvalid(invalid -> invalid.messages().forEach(logger::warning));
```

条件分岐で扱うこともできます。

```java
if (!result.isValid()) {
    for (Exception reason : result.getReasons()) {
        logger.warning(reason.getMessage());
    }
}
```

---

## 不正なときに例外へ変換する

テストや起動時のチェックなど、不正なら処理を止めたい場合は `throwIfInvalid()` を使います。

```kotlin
recipe.validate().throwIfInvalid()
```

スローされるのは `IllegalStateException` です。

- メッセージは `messages()` の内容を 1 件ずつ改行で連結したものです。
- `reasons` の各要素は、その例外の suppressed exception として追加されます。

---

## 自分で ValidationResult を作る

`CRecipe` などの独自実装で `validate()` オーバーライドするときは `ValidationResult` を自分で組み立てて返却する必要があります。
Java からも使えるよう、`companion object` の関数は `@JvmStatic` です。

| 関数 | 概要 |
|------|------|
| `ValidationResult.valid()` | `Valid` を返す |
| `ValidationResult.invalid(reason, vararg others)` | 指定した理由を持つ `Invalid` を返す |
| `ValidationResult.of(reasons)` | `reasons` が空なら `Valid`、そうでなければ `Invalid` を返す |

### Kotlin

`List<Exception>` を `of` へ渡すと `Valid` と `Invalid` をリスト内の要素の数に応じて作り分けます。

```kotlin
class MyRecipe(/* ... */) : CRecipe {
    override fun validate(): ValidationResult {
        val reasons: MutableList<Exception> = super.validate().reasons.toMutableList()
        if (this.name.isBlank()) {
            reasons.add(IllegalStateException("'name' must not be blank."))
        }
        // reasons の中身が空の場合は Valid, そうでない場合は Invalid
        return ValidationResult.of(reasons)
    }
}
```

### Java

```java
@Override
public ValidationResult validate() {
    return this.amount > 0
            ? ValidationResult.valid()
            : ValidationResult.invalid(new IllegalStateException("'amount' must be 1 or more."));
}
```

:::note
`ValidationResult` は `sealed interface` です。
Kotlin では `Valid` / `Invalid` 以外の実装を作れません。
自分の実装を追加せず、上記のファクトリ関数を使ってください。
:::
