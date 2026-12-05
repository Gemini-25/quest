package io.github.gemini25.questlog.designsystem

import org.junit.rules.TestWatcher
import org.junit.runner.Description
import org.robolectric.RuntimeEnvironment

/** 이 테스트를 찍을 글자 배율. [FontScaleRule]이 액티비티가 뜨기 전에 적용한다. */
@Retention(AnnotationRetention.RUNTIME)
@Target(AnnotationTarget.FUNCTION)
annotation class FontScale(val scale: Float)

/**
 * [FontScale]이 붙은 테스트에서 `RuntimeEnvironment.setFontScale`을 부른다.
 * 액티비티의 구성에 들어가야 하므로 컴포즈 규칙보다 바깥(order가 작은 쪽)에 둔다.
 */
class FontScaleRule : TestWatcher() {
    override fun starting(description: Description) {
        description.getAnnotation(FontScale::class.java)?.let { RuntimeEnvironment.setFontScale(it.scale) }
    }

    override fun finished(description: Description) {
        if (description.getAnnotation(FontScale::class.java) != null) RuntimeEnvironment.setFontScale(1f)
    }
}
