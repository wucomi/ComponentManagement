# Component Management Plugin

## 使用方法

### 1. 插件安装

在 `settings.gradle` 中添加：

```groovy
pluginManagement {
    repositories {
        mavenLocal()
        maven { url 'https://jitpack.io' }
    }
    resolutionStrategy {
        eachPlugin {
            if (requested.id.id == 'com.hm.component.plugin') {
                useModule('com.hm.component:plugin:1.0.0')
            }
        }
    }
}

plugins {
    id 'com.hm.component.management'
}

componentManagement {
    // 在这里配置所有组件
}
```

### 2. 完整配置项说明

#### `componentManagement` - 根配置块
| 配置项 | 类型 | 说明 | 示例 |
|--------|------|------|------|
| `group` | Block | 分组配置块，可以有多个 | `group { ... }` |
| `autoUpdate` | Method | 是否自动更新Git仓库，默认false | `autoUpdate true` |

#### `group` - 分组配置块
| 配置项 | 类型 | 说明 | 示例 |
|--------|------|------|------|
| `path(String)` | Method | Git仓库保存路径，默认 `./components` | `path './libs'` |
| `module(String)` | Method | 生成依赖坐标的前缀 | `module 'com.example'` |
| `repository` | Block | 组件配置块，名称自定义 | `repository('SmartNetwork') { ... }` |

#### 组件配置块 `repository`
| 配置项 | 类型 | 说明 | 示例 |
|--------|------|------|------|
| `git` | Block | Git仓库配置 | `git { ... }` |

#### `git` - Git配置块
| 配置项 | 类型 | 必选 | 说明 | 示例 |
|--------|------|------|------|------|
| `url(String)` | Method | 是 | Git仓库地址 | `url 'https://github.com/user/repo.git'` |
| `branch(String)` | Method | 否 | 分支名，优先级: branch > tag > commit | `branch 'main'` |
| `tag(String)` | Method | 否 | 标签名 | `tag 'v1.0.0'` |
| `commit(String)` | Method | 否 | 提交哈希 | `commit 'a1b2c3d4'` |
| `credentials` | Block | 否 | 认证配置 | `credentials { ... }` |

#### `credentials` - 认证配置块
| 配置项 | 类型 | 说明 | 示例 |
|--------|------|------|------|
| `username(String)` | - | HTTPS用户名 | `username 'user'` |
| `password(String)` | - | HTTPS密码/令牌 | `password 'token'` |
| `privateKeyPath(String)` | - | SSH私钥路径 | `privateKeyPath '~/.ssh/id_rsa'` |
| `passphrase(String)` | - | SSH私钥密码 | `passphrase 'pass'` |

### 3. 使用示例

```groovy
componentManagement {
    autoUpdate = true  // 自动更新Git仓库

    // 分组1
    group {
        module 'com.hik.base'
        path './base'

        repository('SmartNetwork') {
            git {
                url 'https://github.com/user/http-client.git'
                branch 'main'

                credentials {
                    username 'user'
                    password 'token'
                }
            }
        }

        repository('logger') {
            git {
                url 'git@github.com:user/logger.git'
                tag 'v1.0.0'

                credentials {
                    privateKeyPath '~/.ssh/id_rsa'
                }
            }
        }
    }

    // 分组2
    group {
        module 'com.hik.business'
        path './business'
		repository('album') {
            git {
                url 'git@github.com:user/album.git'
            }
        }
    }
}
```

### 4. 依赖使用

```groovy
dependencies {
    implementation 'com.hik.base.SmartNetwork:okhttp:1.0.0'
    implementation 'com.hik.base.logger:logger-library:1.0.0'
    implementation 'com.hik.business.album:album-library:1.0.0'
}
