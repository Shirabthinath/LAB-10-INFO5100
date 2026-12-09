package proof.util;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class CollegeEmailTest {

    @Test
    public void eduAddressesPass() {
        assertTrue(CollegeEmail.isCollegeEmail("ava.chen@campus.edu"));
        assertTrue(CollegeEmail.isCollegeEmail("a.b@student.northeastern.edu"));
        assertTrue(CollegeEmail.isCollegeEmail("  Ava.Chen@Campus.EDU  "));
    }

    @Test
    public void countryCollegeDomainsPass() {
        assertTrue(CollegeEmail.isCollegeEmail("sam@uni.edu.au"));
        assertTrue(CollegeEmail.isCollegeEmail("sam@ox.ac.uk"));
    }

    @Test
    public void everydayMailProvidersFail() {
        assertFalse(CollegeEmail.isCollegeEmail("ava@gmail.com"));
        assertFalse(CollegeEmail.isCollegeEmail("ava@outlook.com"));
    }

    @Test
    public void lookAlikeDomainsFail() {
        assertFalse(CollegeEmail.isCollegeEmail("ava@edu.com"));
        assertFalse(CollegeEmail.isCollegeEmail("ava@fakeedu.com"));
        assertFalse(CollegeEmail.isCollegeEmail("ava@campus.edu.com"));
        assertFalse(CollegeEmail.isCollegeEmail("ava@campus.ac.com"));
        assertFalse(CollegeEmail.isCollegeEmail("ava@ac.uk"));
    }

    @Test
    public void malformedAddressesFail() {
        assertFalse(CollegeEmail.isCollegeEmail(null));
        assertFalse(CollegeEmail.isCollegeEmail(""));
        assertFalse(CollegeEmail.isCollegeEmail("   "));
        assertFalse(CollegeEmail.isCollegeEmail("campus.edu"));
        assertFalse(CollegeEmail.isCollegeEmail("a@b@campus.edu"));
        assertFalse(CollegeEmail.isCollegeEmail("ava@.edu"));
        assertFalse(CollegeEmail.isCollegeEmail("ava@edu"));
        assertFalse(CollegeEmail.isCollegeEmail("@campus.edu"));
    }
}
