package io.github.lapdv3012.stringbinder

class StringBinderWrapper(impl: String) : IStringBinder {

    private val stringBinerImpl: IStringBinder = try {
        Class.forName(impl).getDeclaredConstructor().newInstance() as IStringBinder
    } catch (e: ClassNotFoundException) {
        e.printStackTrace()
        throw IllegalArgumentException("StringBinder implementation class not found: $impl")
    } catch (e: InstantiationException) {
        throw IllegalArgumentException("StringBinder implementation class new instance failed: ${e.message}")
    } catch (e: Exception) {
        throw IllegalArgumentException("StringBinder implementation class create instance failed: ${e.message}")
    }

    override fun encrypt(data: String, key: ByteArray): ByteArray {
        return stringBinerImpl.encrypt(data, key)
    }

    override fun decrypt(data: ByteArray, key: ByteArray): String {
        return stringBinerImpl.decrypt(data, key)
    }

    override fun shouldBinder(data: String): Boolean {
        return stringBinerImpl.shouldBinder(data)
    }
}
