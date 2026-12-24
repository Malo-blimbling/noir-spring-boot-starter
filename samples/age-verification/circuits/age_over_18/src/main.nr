// Proves that `current_year - birth_year >= min_age` without revealing `birth_year`.
//
// DEMO ONLY: the birth year is not attested by anyone, so a user could lie about it.
// A production circuit must also verify a signature from a trusted issuer
// (government, university, KYC provider) over the private data.
fn main(birth_year: u32, current_year: pub u32, min_age: pub u32) {
    assert(birth_year <= current_year, "birth year is in the future");
    assert(current_year - birth_year >= min_age, "minimum age not reached");
}

#[test]
fn accepts_adult() {
    main(2000, 2026, 18);
}

#[test(should_fail_with = "minimum age not reached")]
fn rejects_minor() {
    main(2012, 2026, 18);
}
