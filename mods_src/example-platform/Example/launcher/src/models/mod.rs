use crate::config::Settings;
use serde::Deserialize;
#[derive(Deserialize)]
#[serde(tag = "op", content = "data", rename_all = "lowercase")]
pub enum Action {
    Init,
    Login {
        name: String,
        password: String,
        remember: bool,
    },
    Register,
    Recover,
    Folder,
    GameFolder,
    Site,
    Logout,
    Account,
    Drag,
    Max,
    Min,
    Close,
    Save(Settings),
    News,
    Verify,
    Run(Settings),
    Cancel,
}
pub enum Event {
    Input(String),
    Output(serde_json::Value),
    Done,
}
