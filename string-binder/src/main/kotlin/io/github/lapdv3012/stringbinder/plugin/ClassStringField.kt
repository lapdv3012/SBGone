package io.github.lapdv3012.stringbinder.plugin

internal data class ClassStringField(
    var name: String,
    var value: String?
) {
    companion object {
        const val STRING_DESC = "Ljava/lang/String;"
    }
}
