pluginManagement {
    repositories {
        maven { setUrl("https://maven.aliyun.com/repository/public") }
        maven { setUrl("https://maven.aliyun.com/repository/google") }
        maven { setUrl("https://maven.aliyun.com/repository/gradle-plugin") }
        maven { setUrl("https://maven.aliyun.com/repository/central")  }
        // 华为云镜像
        maven { setUrl("https://repo.huaweicloud.com/repository/maven/") }

        // 腾讯云镜像
        maven { setUrl("https://mirrors.cloud.tencent.com/nexus/repository/maven-public/") }

        // 网易镜像
        maven { setUrl("https://mirrors.163.com/maven/repository/maven-public/") }

        // 首都在线
        maven { setUrl("https://maven.oscs.oschina.net/content/groups/public/") }

        // 保留中央仓库
        mavenCentral()
        gradlePluginPortal()


    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        maven { setUrl("https://maven.aliyun.com/repository/public") }
        maven { setUrl("https://maven.aliyun.com/repository/google") }
        maven { setUrl("https://maven.aliyun.com/repository/gradle-plugin") }
        maven { setUrl("https://maven.aliyun.com/repository/central")  }
        // 华为云镜像
        maven { setUrl("https://repo.huaweicloud.com/repository/maven/") }

        // 腾讯云镜像
        maven { setUrl("https://mirrors.cloud.tencent.com/nexus/repository/maven-public/") }

        // 网易镜像
        maven { setUrl("https://mirrors.163.com/maven/repository/maven-public/") }

        // 首都在线
        maven { setUrl("https://maven.oscs.oschina.net/content/groups/public/") }

        // 保留中央仓库
        mavenCentral()
        gradlePluginPortal()
    }
}

rootProject.name = "tagFile"
include(":app")
 