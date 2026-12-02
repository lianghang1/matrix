# Matrix 项目开发规范

本文件记录团队确认的硬性约定，所有新增 / 修改代码必须遵守。框架能力统一放 `matrix-boot`，业务项目 `matrix` 只做业务装配与实现。

## 1. 查询：三条通路，全链路统一，禁止混用（强制）

涉及**列表查询、分页、多表关联检索**的接口，一律走 `matrix-boot-data` 的动态检索能力。它提供三条**互相独立、不可交叉**的查询通路。每条通路从「检索模型 → 参数协议 → 执行入口」必须**全程自洽**，禁止一半用 A、一半用 B。

| 通路 | 检索模型（注解） | 参数协议 | 执行入口 | 结果类 |
|---|---|---|---|---|
| ① 原生 bean-searcher | `@SearchBean(tables="...")` + `@DbField("...")` | 原生 `字段_op=值`（如 `username-cn=张`） | 注入原生 `BeanSearcher`，`beanSearcher.search(Bean.class, request.getParameterMap())` | 检索 Bean 本身 |
| ② QueryX 基础 | **JPA 实体**（`@Table` / `@Column`），不写检索注解 | X 前缀 `OP_字段=值`（`EQ_status=1`），OR 用 `\|\|`，多值用逗号 | `QueryUtilsX.parse(request.getParameterMap())` → `doQuery/doListQuery/doCount(filters, pageable, 实体.class)` | **JPA 实体** |
| ③ QueryPlan | 计划类 `@TableX` + `@JoinTableX` + `@ColumnX`（+ `@FixedFilter` 固定条件） | 同通路②，另加 `plan=计划类名` 选计划 | `@QueryPlanX` 白名单 + `QueryUtilsX.resolvePlan(...)` → `doQuery(..., planClass)` | 计划类本身 |

### 1.1 硬性禁止

- **禁止混用**：通路①不得调 `QueryUtilsX` / `QueryFilterX`；通路②③不得用 `@SearchBean` / 原生 `op` 协议；三种注解（`@SearchBean` / `@Column` / `@TableX`）不得出现在同一个类上。
- 禁止 JPA `findAll()` / `JpaRepository` 派生查询直接返回列表；禁止 service 手写拼 SQL 检索；禁止 controller 一长串 `@RequestParam` 堆查询条件。
- 通路②的结果类**必须是 JPA 实体**：`MatrixMetaResolver` 对非 `@TableX` 类走 `synthesizeEntity()`，按 `@Table` / `@Column` 合成元数据，普通 POJO 不适用。
- 原生 SQL 仅兜底：用 `QueryUtilsX.doNativeQuery(...)`，必须 `?` 占位传参，禁止字符串拼接。

### 1.2 参数来源（统一）

controller 的查询参数**直接从 `HttpServletRequest` 提取 map**，不逐个绑定：

- 通路② `QueryUtilsX.parse(request.getParameterMap())` 已兼容 value 为 `String[]`（单值取首个，多值靠 `||` / 逗号表达），无需再拍平。
- 通路①原生协议由 bean-searcher 自身处理 `getParameterMap()`。
- 不要自造 request→map 拍平工具：bean-searcher 的 `ARRAY_KEYS` 是其内部随机常量，只有它自己的 `ArrayValueParamFilter` 认识，照搬一份到框架无法互通。

### 1.3 数据权限

query 通路的租户 / 部门过滤由 starter 的 `ParamFilter` / `QueryInterceptor` 自动注入，业务不在检索模型里手写 `tenant_id` / `dept_id`。

## 2. Controller 规范（强制）

- **只用 GET 和 POST**，不用 PUT / DELETE / PATCH。
- **GET** 承载查询：从 request 直接提取参数 map 走 data 模块（见 1.2）。
- **POST** 承载写操作与动作：请求体**必须是 JSON**，用 `@RequestBody` + DTO（带 `@Valid` 校验），不用 `@RequestParam` 堆参数。

### 2.1 通用 CRUD 分层（纯单表资源优先复用）

平台基础层已提供自下而上的通用 CRUD 骨架，纯单表维护型资源**不再手写** list/get/save/delete：

| 层 | 位置 | 职责 |
|---|---|---|
| `BaseService<E extends BaseEntity>` | matrix-boot-data | `get`（逻辑删除过滤，查不到返回 null）/`exists`/`list`/`page`/`count`（走 query 通路，实体泛型自动解析）/`save`/`delete`（逻辑删除）；写操作内部用 `require(id)` 兜 NOT_FOUND，差异方法留子类 |
| `DeletedParamFilter` / `@IncludeDeleted` | matrix-boot-data | query 通路自动注入 `deleted=false`（检索类含 `deleted` 字段才生效），前端不可篡改；查已删除数据须服务端标 `@IncludeDeleted`，与 `@TenantIgnore` 正交可叠加 |
| `BaseCrudController<E,D,S>` | matrix-boot-web | 固定 list/get/save/delete 四个端点的 HTTP 契约与 Service 编排；子类构造器传 Service 与实体 Class 即零方法接入；三处可覆盖点 `filtersOf`（改写条件）/`toEntity`（装配实体）/`beforeDelete`（删除前钩子）；`/list` 走子类实体、`/list/{plan}` 走 `@QueryPlanX` 白名单检索模型 |

- **系统字段命名固定**：租户字段一律 `tenantId`（列 `tenant_id`）、逻辑删除标记一律 `deleted`（列 `deleted`），三条通路（findById 兜底 / Hibernate Filter / query ParamFilter）统一按字段名探测，不再支持自定义字段名（框架已移除 `@TenantIdField`）。
- 页码基准**全平台统一 1 基**（对齐 common 的 `PageParam`/`PageResult`），禁止再用 `PageRequest.of(page,size)` 的 0 基裸语义。
- `BaseCrudController` 的 plan/entity 派发是**派发器**而非通路混用：命中哪条通路该通路全程自洽，默认实体由后端写死、plan 只能选 `@QueryPlanX` 白名单内的类。
- **强业务特化资源不接基类**：如 config（加密/分组/明文副本）、dict（平台兜底/幂等 upsert）、iam 授权动作——它们保留各自的 Service/Controller 实现，只让 Service 继承 `BaseService` 复用 `get/delete` 骨架，Controller 保持特化端点不动。判定标准：写操作带业务规则（加密/兜底/唯一键/复杂装配）即不套 `save` 模板。

## 3. 认证与 Spring Security 边界

- matrix 只用 Spring Security 做**授权边界**：`SecurityFilterChain` + `anyRequest().authenticated()` 兜底、`@Anonymous` → permitAll、`TokenAuthenticationFilter` → `SecurityContextHolder`、`BCryptPasswordEncoder`、401/403 统一 JSON。

### 3.1 授权：权限码模式为主，URL 模式可选

- **业务授权用 `@RequirePerm` 权限标识注解（强制）**，与芋道 / RuoYi 主流一致。URL 只做认证边界（`anyRequest().authenticated()`），不再承载业务授权。权限判断全局生效，与当前路由 / 菜单无关；同一权限点（如「选择用户列表」）可被多个业务界面复用，配一次即可。
- `@RequirePerm` 在 `matrix-boot-web`，注解与裁决拦截器同模块内聚。标注在 controller 类上（对整个类生效，含从 `BaseCrudController` 继承的方法）或方法上（覆盖类级）。`value` 多值默认 any-of，`mode=ALL` 为 all-of。`RequirePermInterceptor`（MVC HandlerInterceptor，不用 AOP）调用 `PermissionChecker.require/requireAll`，未登录 401、无权 403；`@Anonymous` 优先短路。**不用 AOP 切面**：避免全局 CGLIB 代理与 JDK 版本冲突，且只对 HTTP 接口生效、语义更准。
- **继承 `BaseCrudController` 的权限标注范式（强制）**：基类五个端点标 `@CrudPermSlot(LIST/GET/SAVE/DELETE)` 声明槽位（显式映射，不靠方法名猜），子类 controller 类级标 `@CrudPerm(list/get/save/delete=权限码)` 按槽位声明各端点权限码——读写同权就四槽位填同一码（如 `UserController`），要分离就写 `save`/`delete` 不同的码（如 `CemeteryAreaController` 的 read/write）。为什么用槽位而不是方法名匹配：基类将来新增端点只需加枚举值 + 方法标槽位 + 子类补属性，拦截器不依赖方法名，重命名/扩展都不失效。**两套注解职责分清**：类级 `@RequirePerm` 兜底该 controller 的全部自定义端点（detail/resetPassword/assignRoles 等没标方法级注解的），`@CrudPerm` 只管五个 CRUD 槽位；拦截器优先级 = 方法级 `@RequirePerm` > 端点槽位 `@CrudPermSlot`+`@CrudPerm` > 类级 `@RequirePerm` > 放行。自定义动作（重置密码/分配角色/敏感明文）仍用方法级 `@RequirePerm` 单独标。禁止往基类塞权限判断代码或构造器传码——注解值必须编译期常量，命令式会从声明式退化为编程式。
- **权限标识配置在菜单 F 类型权限项**（`sys_menu.permission`），通过 `sys_role_menu` 分配给角色。F 是纯权限项，界面按钮与全局权限都用 F；挂在菜单树下只为授权界面展示，勾选不获得父菜单权限。前端用框架已有的 `v-access:code="'platform:user:list'"` 指令控制按钮显隐——它判断 `accessStore.accessCodes`（登录时 `/me` 返回的全局 permissions 集），与当前路由无关，无需另造 `v-permission`。
- **业务授权模式二选一（`matrix-boot.security.permission-mode`，默认 `code`）**：启动期一次性装配，一个系统约定用一种模式，两种授权不混用、不做运行时切换。
  - `code`（默认，推荐）：只挂 `RequirePermInterceptor`，`@RequirePerm` / `@CrudPerm` 是唯一业务授权来源。
  - `url`（可选，兜底无法加注解的遗留/三方接口）：只挂 `UrlPermissionInterceptor`，`UrlPermissionProvider`（业务实现 `MenuUrlPermissionProvider`，读 `sys_menu.api_pattern` → permission）是唯一来源；此模式下注解不读。
  - 无论哪种模式，认证边界 `anyRequest().authenticated()` + `@Anonymous` + `permit-urls` 都生效，`PermissionChecker` Bean 始终保留（编程式 has/require 与脱敏豁免用）。
- `matrix-boot.security.url-permission-strict`（默认 `false`）：仅 URL 模式下有意义——未命中任何规则的 URL 是否 403（fail-closed）。`code` 模式下该开关无效。无论取值 `@Anonymous` 与 `permit-urls` 始终放行。
- **禁止引入 actuator / 健康检查 / 指标暴露端点**（`/actuator/**` 等）：安全审计不允许，框架已移除 observability starter 及相关埋点；系统不对外暴露任何自带状态接口。
- 认证**动作**按业务实现（与芋道 ruoyi-vue-pro 同构，不用 `AuthenticationManager` / `DaoAuthenticationProvider` / 表单登录），但必须：
  - 多登录方式归一到统一的认证策略接口（`AuthenticationStrategy`），再走公用的登录装配 `LoginAssembler`。
  - 当前用户一律用 `LoginContext.current()`，禁止裸用 `SecurityContextHolder` 取业务身份。
  - `accountType` 由认证策略决定，禁止在 token 装配处写死覆盖。

### 3.2 接口传输加解密（混合加密，按需开启）

- **默认关闭**，配置 `matrix-boot.api-crypto.enabled=true` 才生效；私钥必须走环境变量 `API_CRYPTO_PRIVATE_KEY`（Base64 PKCS#8），禁止硬编码。
- **双模式二选一**（`matrix-boot.api-crypto.mode`，默认 `annotation`）：`annotation` 默认不加密、标 `@ApiCrypto` 才加密；`global` 默认全加密、标 `@ApiCryptoIgnore` 才豁免（配合 `exclude-paths` 排除登录/静态等）。`@ApiCryptoIgnore` 优先级最高。
- **混合加密**：客户端每次随机生成 16 字节对称 key → 非对称公钥加密后放进请求 `encKey` → 对称 key 加密内层载荷放进 `data`；服务端私钥解出 key，响应用**同一把 key** 加密 `R.data`，前端用原 key 解。非对称 `RSA`/`SM2`、对称 `AES-CBC`/`SM4-CBC` 可切（信创走 SM2+SM4），切换只改配置。
- **报文结构**：请求外层 `{encKey, data}`（明文）；`data` 解密后 `{nonce, timestamp, body}`，`body` 才是业务 DTO。响应保持标准 `R{code,message,data,traceId}` 结构，`code/message/traceId` 明文、只有 `data` 是密文，解密后直接是业务对象。
- **范围**：只做 JSON body（POST/PUT/PATCH/DELETE），GET / form / multipart 不参与。
- **失败处理**：请求侧判定要加密但 key 缺失/损坏/重放/时间戳越界 → 在 `RequestBodyAdvice` 阶段抛 `BizException(CRYPTO_ERROR)`，由 `GlobalExceptionHandler` 统一返回**无 data** 的失败响应，绝不静默降级把密文交给业务；响应侧需要加密但 key 丢失时同样抛 `BizException(CRYPTO_ERROR)`，不返回明文。业务异常由全局异常处理器写 `SYSTEM_EXCEPTION` attribute，供访问日志统一落库。
- **落点在 MVC 双 Advice（非 Filter）**：判定与解密都在 Spring MVC 的 `RequestBodyAdvice` 阶段完成——请求侧 `ApiRequestAdvice`（web.response）在 `supports(...)` 里先判 `matrix-boot.api-crypto.enabled` 开关，开启后借 `ApiCryptoModeResolver` 判定本请求是否加密（先确认 JSON converter，再依次判 `@ApiCryptoIgnore` / `@ApiCrypto` / global + `exclude-paths`），命中即 `ApiCryptoContext.markActive()` 打标；`beforeBodyRead(...)` 读信封、私钥解对称 key、对称解密内层、校验 nonce/timestamp，用解密出的 `body` 重建 UTF-8 输入流交回 Controller（**参数解密后的明文会还原进 Controller 的 DTO**）。响应侧 `ApiResponseAdvice`（web.response）是**唯一**的响应 Advice，兼统一包装与加密，只读 `ApiCryptoContext.isActive()` 决定是否加密，不重复判定。注解判定必须留在 MVC 层：Filter 阶段拿不到 `MethodParameter`/HandlerMethod 注解。
- **上下文**：`ApiCryptoContext` 用阿里 `TransmittableThreadLocal` 存对称 key 与 active 标记，与登录身份上下文一致——经线程池 / `@Async` 提交的任务同样读得到提交那一刻的密钥与标记（线程池须经 `MatrixExecutors` 装饰）。请求结束时 `ApiCryptoCleanupFilter`（`HIGHEST_PRECEDENCE`，最外层）在 finally 调用 `ApiCryptoContext.clear()`，只清理不参与加解密。
- **统一响应包装**（与加密合并为同一个 `ApiResponseAdvice`）：`matrix-boot.response-wrap.enabled` 默认 `true`，Controller 返回值统一包装为 `R`；标 `@ApiResponseIgnore` 的方法 / 类**只跳过包装**（不影响加密）；已是 `R` 的不重复包装但仍走加密；`String` 返回序列化整个 `R` 并设 `application/json;charset=UTF-8`；文件流 / `Resource` / 流式响应原样放行；兼容 `ResponseEntity`。关闭包装但需要加密时强制包 `R`，保证密文有载体。
- **通用工具**：`CryptoUtils`（core.crypto）是无状态静态加解密入口——`encrypt/decrypt(algorithm,key,·)`、`asymmetricEncrypt/Decrypt(algorithm,base64Key,·)`、`generateSymmetricKey()`、`generateKeyPair(algorithm)`、`wrapPayload/unwrapPayload`。业务中任何需要加解密的地方直接用它，算法名作参数、不依赖容器；框架内部 Advice 也走它。线下生成密钥对用 `CryptoUtils.generateKeyPair("RSA"|"SM2")`，返回 `[私钥, 公钥]` Base64，公钥线下下发客户端。

### 3.3 统一访问日志（一次请求一条，全量落库）

- **载体**：`sys_access_log` 表，一次 HTTP 请求一条，覆盖成功、业务失败、参数校验失败、权限拒绝、解密失败——弥补旧 AOP 切面只记进入 controller 方法的缺口。
- **采集**：`AccessLogFilter`（web.log），order = `FilterOrder.ACCESS_LOG`，在 `ApiCryptoCleanupFilter` 之内、仅次其外层，任何到达 Servlet 的请求（含解密失败）都在 finally 统一采集。明文读 `PLAIN_REQUEST_BODY`/`PLAIN_RESPONSE_BODY` attribute（请求侧 `ApiRequestAdvice` 解密成功后写明文请求、响应侧 `ApiResponseAdvice` 加密前写明文响应），读不到回退到自身 `ContentCachingRequestWrapper/ResponseWrapper` 缓存（未加密请求）——不吞流、不影响业务。
- **落库解耦**：框架只定义 `AccessLogRecord`（采集 POJO）+ `AccessLogRecorder`（扩展点接口），不依赖业务实体；业务仓 `AccessLogRecorderImpl` 实现落库到 `sys_access_log`，异步提交 `matrixAsyncExecutor`、全程吞异常。缺席实现时退化为一行纲要级文件日志。
- **身份/异常桥接**：认证成功后 `IdentityContextSupport.applyUser(user, request)` 统一写 `LoginContext`/`SecurityContext` 与身份快照 attribute（`AccessLogAttributes.IDENTITY`，`AccessIdentity`）；访问日志 Filter 从 attribute 读——Filter 后置时 `LoginContext` 已清理，request attribute 才是稳定载体。业务异常与解密失败统一由 `GlobalExceptionHandler` 写 `SYSTEM_EXCEPTION` attribute（解密失败在 MVC `RequestBodyAdvice` 阶段抛出，全局异常处理器可捕获）。
- **字段集**：traceId / userId / username / userType / tenantId / method / uri / query / 入参 / IP+归属地 / UA→browser·os / deviceId / httpStatus / resultCode / resultMsg / success / errorMsg·stack / 响应 / 起止时间·耗时。（module/operation 属操作日志语义，访问日志不采集。）
- **安全边界**：入参/响应/异常/query 一律过 `AccessLogSanitizer` 脱敏（password/token/secret 等）+ 截断（body 上限 64KB、堆栈 32KB），原文不落库；文件下载/SSE/multipart/静态资源跳过 body 采集。
- **配置**：`matrix-boot.web.access-log-filter-enabled`（默认 true）、`access-log-record-body`（默认 true）、`access-log-exclude-urls`。旧的 `TraceIdFilter` START 行与 `AccessLogAspect` 文件 END 行仍保留，作为轻量到达性证明；完整画像以 `sys_access_log` 为准。
- **表定位**：`sys_access_log` 不加租户 `@Filter`（平台级全量审计，匿名请求与跨租户排查都要能查；且异步落库无登录上下文），tenantId 仅作普通字段记录，同 `SysLoginLog` 先例。

## 4. 分层与模块边界

- 能力下沉：可复用的通用能力放 `matrix-boot`，matrix 只写业务实现与 SPI 实现。
- **三层地基依赖方向（强制）**：`core` ← `data` ← `web` 单向无环。`core` 是纯地基（`R`/异常/JSON/枚举/HTTP 客户端/身份载体 `LoginContext`·`LoginUser`/数据权限决策契约/加解密算法），不依赖任何上层；`data` 只依赖 core（JPA/检索/多租户/数据权限执行）；`web` 依赖 core + data（安全/日志/API 加解密/CRUD 基类）。`starters/` 的叶子能力按需依赖这三层之一，彼此不横向依赖。
- **身份与审计取值（强制）**：当前用户一律 `LoginContext.current()`（core），禁止裸用 `SecurityContextHolder` 取业务身份；审计人 `createBy/updateBy` 取 `LoginUser.accountId` 的字符串形式，数据权限决策取 `LoginUser.dataScope` 一线字段——两者都直读 core 身份上下文，**不得再引入中间 Holder 转发或同步钩子**。
- **注解 / 切面 / 序列化器同模块内聚（强制）**：三者必须放同一模块的 `annotation/`、`aspect/`、`serializer/` 包；纯契约（接口/枚举/数据模型，如 `@DataScope` 的决策类型）下沉 core，实现与切面留执行层（data / web），禁止注解与切面跨模块拆分。
- **模块粒度（强制）**：主代码 ≤ 5 类且无自动装配逻辑的，不单独立 starter——并入对应层（core/data/web）；纯资源（如 logback 模板）并入 web 或宿主。starter 只承载彼此独立、可单独选装的叶子能力（自动装配 / AOP / 监听器 / Bean 替换）。
- 建表统一 Liquibase，JPA 实体只保留 `@Column(name=...)`，不写 `nullable` / `length`。
- changelog 组织规范（includeAll 统一目录）：
  - 各模块把建表脚本放自己 `src/main/resources/db/changelog/`，打包后 classpath 合并为同一目录；宿主 `master.xml` 仅一行 `<includeAll path="db/changelog/"/>`，新增模块只丢脚本、master 永不改。
  - 文件名按「模块内序号递增、跨模块独立」：`001-iam-schema.xml`、`002-iam-schema.xml`、`001-support-schema.xml`；同模块靠序号保证有序，跨模块禁止外键依赖（各自为政，互不写对方表）。includeAll 按完整文件名字典序加载，序号务必补零对齐。
  - 该目录只放建表脚本，保持平铺（4.9.1 的 includeAll 不递归子目录，子目录会被静默忽略）；不要放 master 或中转 include 文件，避免自引用/重复加载。
  - **开发阶段：每个模块只保留一份建表脚本（如 `001-iam-schema.xml`），表结构变更一律直接改这份脚本的 `createTable` + drop 库重建，禁止新增 `addColumn` 增量 changeSet、禁止堆多份脚本**；只有真正投入生产、库不可删后，才用新增 changeSet 做增量迁移。
- starter 之间只允许单向无环依赖；出现「为用一个工具类而拖入整个 starter」时，拆出轻量 core 子模块供复用，不直接跨依赖。
- **缓存抽象与 Redis 基建分离**：`starter-cache`（Spring Cache 两级实现，Caffeine L1 + Redis L2）与 `starter-redis`（RedisOps 薄门面 + SerialOps）是两个独立 starter。cache 对 `data-redis` 是 optional 依赖——Redis 在场走两级、缺席退化为纯 Caffeine，不强行绑定 Redis；需要两级缓存的业务须显式同时引入 `starter-cache` + `starter-redis`（后者提供 L2 的 `StringRedisTemplate`）。只用 RedisOps/SerialOps 的业务只引 `starter-redis`。
