//! YTX's home feed, made light before Kotlin reads it: a YouTube answer is one to two megabytes of JSON, most of it page frames, tracking
//! and logging. This keeps only the parts the feed reader looks at (the video entries and the next-page token), in their order, and drops
//! the tracking fields inside them, so Kotlin's JSON reader gets a page several times smaller. Called through JNI (`YtFeedNative.prune`).

mod jni_guard;
use jni::objects::{JClass, JString};
use jni::sys::jstring;
use jni::JNIEnv;
use serde_json::{Map, Value};

/// The entries the feed reader turns into videos or the next-page token (Account.parseFeed).
const KEEP: &[&str] = &[
    "videoRenderer",
    "gridVideoRenderer",
    "compactVideoRenderer",
    "playlistVideoRenderer",
    "lockupViewModel",
    "continuationItemRenderer",
    "continuationItemViewModel",
];

/// Fields no reader looks at: long opaque strings on every entry.
const DROP: &[&str] = &["trackingParams", "clickTrackingParams", "loggingDirectives", "loggingContext", "serializedContextData"];

fn strip(v: &mut Value) {
    match v {
        Value::Object(m) => {
            for k in DROP {
                m.shift_remove(*k);
            }
            for (_, c) in m.iter_mut() {
                strip(c);
            }
        }
        Value::Array(a) => a.iter_mut().for_each(strip),
        _ => {}
    }
}

fn collect(v: Value, out: &mut Vec<Value>) {
    match v {
        Value::Object(m) => {
            for (k, c) in m {
                if c.is_object() && KEEP.contains(&k.as_str()) {
                    let mut c = c;
                    strip(&mut c);
                    let mut one = Map::new();
                    one.insert(k, c);
                    out.push(Value::Object(one));
                } else {
                    collect(c, out);
                }
            }
        }
        Value::Array(a) => a.into_iter().for_each(|c| collect(c, out)),
        _ => {}
    }
}

/// The answer [json] cut down to `{"i":[{"videoRenderer":{…}}, …]}`; None when it is not JSON.
pub fn prune(json: &str) -> Option<String> {
    let root: Value = serde_json::from_str(json).ok()?;
    let mut out = Vec::new();
    collect(root, &mut out);
    let mut m = Map::new();
    m.insert("i".into(), Value::Array(out));
    serde_json::to_string(&Value::Object(m)).ok()
}

#[no_mangle]
pub extern "system" fn Java_com_umutk_pulse_extras_ytx_YtFeedNative_prune<'l>(mut env: JNIEnv<'l>, _c: JClass<'l>, json: JString<'l>) -> jstring {
    crate::jni_guard::guard("prune", std::ptr::null_mut(), move || {
        let s: String = match env.get_string(&json) {
            Ok(s) => s.into(),
            Err(_) => return std::ptr::null_mut(),
        };
        match prune(&s).and_then(|p| env.new_string(p).ok()) {
            Some(j) => j.into_raw(),
            None => std::ptr::null_mut(),
        }
    })
}

#[cfg(test)]
mod tests {
    use super::*;
    #[test]
    fn keeps_entries_in_order() {
        let j = r#"{"responseContext":{"x":1},"contents":{"a":[{"richItemRenderer":{"content":{"videoRenderer":{"videoId":"A","trackingParams":"zz","title":{"runs":[{"text":"t"}]}}}}},{"richItemRenderer":{"content":{"lockupViewModel":{"contentId":"B"}}}},{"continuationItemRenderer":{"continuationEndpoint":{"continuationCommand":{"token":"N"}}}}]}}"#;
        let p = prune(j).unwrap();
        assert_eq!(p, r#"{"i":[{"videoRenderer":{"videoId":"A","title":{"runs":[{"text":"t"}]}}},{"lockupViewModel":{"contentId":"B"}},{"continuationItemRenderer":{"continuationEndpoint":{"continuationCommand":{"token":"N"}}}}]}"#);
    }
}
