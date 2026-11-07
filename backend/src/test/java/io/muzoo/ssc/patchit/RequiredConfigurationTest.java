package io.muzoo.ssc.patchit;

import org.junit.jupiter.api.Test;

class RequiredConfigurationTest {
    @Test
    void validatesSyntheticSuccessAndFailurePaths() {
        RequiredConfigurationSmoke.main(new String[0]);
    }
}
