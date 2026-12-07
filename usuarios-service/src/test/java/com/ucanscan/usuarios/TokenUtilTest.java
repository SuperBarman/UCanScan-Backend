package com.ucanscan.usuarios;

import com.ucanscan.usuarios.security.TokenUtil;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class TokenUtilTest {
    @Test void creaTokensDistintos() {
        assertNotEquals(TokenUtil.crear(), TokenUtil.crear());
    }
    @Test void hashEsReproducible() {
        assertEquals(TokenUtil.hash("abc"), TokenUtil.hash("abc"));
    }
    @Test void hashNoEsElToken() {
        String token = TokenUtil.crear();
        assertNotEquals(token, TokenUtil.hash(token));
    }
}
