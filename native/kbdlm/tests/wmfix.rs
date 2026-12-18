use pulse_lm::wmfix::Fixer;
#[test]
fn fixes_turkish_and_english() {
    let tr = std::fs::read_to_string("../../app/src/main/assets/kbd/tr.txt").unwrap();
    let en = std::fs::read_to_string("../../app/src/main/assets/kbd/en.txt").unwrap();
    let mut t = Fixer::new(&tr, &["qwertyuıopğü", "asdfghjklşi", "zxcvbnmöç"]).unwrap();
    let mut e = Fixer::new(&en, &["qwertyuiop", "asdfghjkl", "zxcvbnm"]).unwrap();
    let t0 = std::time::Instant::now();
    for w in ["merhabq", "nasılsn", "gelyorum", "teşekkürker", "bugn"] { println!("tr {w} -> {:?}", t.search(w, 3)); }
    for w in ["twst", "helo", "teh", "recieve", "becuase"] { println!("en {w} -> {:?}", e.search(w, 3)); }
    println!("10 searches in {:?}", t0.elapsed());
}

#[test]
fn several_slips_on_a_long_word() {
    let tr = std::fs::read_to_string("../../app/src/main/assets/kbd/tr.txt").unwrap();
    let mut t = Fixer::new(&tr, &["qwertyuıopğü", "asdfghjklşi", "zxcvbnmöç"]).unwrap();
    // two edits cannot reach it, three can
    assert!(t.search_edits("isiyyprum", 3, 2).iter().all(|c| c.0 != "istiyorum"));
    assert_eq!(t.search_edits("isiyyprum", 3, 3).first().map(|c| c.0.as_str()), Some("istiyorum"));
    assert_eq!(t.search_edits("teşekürker", 3, 3).first().map(|c| c.0.as_str()), Some("teşekkürler"));
}
