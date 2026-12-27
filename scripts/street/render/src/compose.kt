package androidx.compose.runtime
import kotlin.reflect.KProperty
class MutableState<T>(var value: T)
class MutableIntState(var intValue: Int)
class MutableFloatState(var floatValue: Float)
fun <T> mutableStateOf(v: T) = MutableState(v)
fun mutableIntStateOf(v: Int) = MutableIntState(v)
operator fun <T> MutableState<T>.getValue(a: Any?, b: KProperty<*>): T = value
operator fun <T> MutableState<T>.setValue(a: Any?, b: KProperty<*>, v: T) { value = v }
operator fun MutableIntState.getValue(a: Any?, b: KProperty<*>): Int = intValue
operator fun MutableIntState.setValue(a: Any?, b: KProperty<*>, v: Int) { intValue = v }
fun mutableFloatStateOf(v: Float) = MutableFloatState(v)
operator fun MutableFloatState.getValue(a: Any?, b: KProperty<*>): Float = floatValue
operator fun MutableFloatState.setValue(a: Any?, b: KProperty<*>, v: Float) { floatValue = v }
