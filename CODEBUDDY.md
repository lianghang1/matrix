# Matrix 项目开发规范

本文件记录团队确认的硬性约定，所有新增 / 修改代码必须遵守。框架能力统一放 `matrix-boot`，业务项目 `matrix` 只做业务装配与实现。

## 1. 查询：一个协议、两个底层（强制）

所有列表 / 分页 / 多表检索统一用 **`MapBuilder` 协议**（bean-searcher 官方 `MapUtils` 构建），底层按检索模型分两条通路。**参数写法只有一套**，业务只学一次。

| 通路 | 检索模型 | 执行入口 | 底层 | 适用 |
|---|---|---|---|---|
| JPA 实体 | JPA 实体（`@Entity` + `@Table` / `@Column`） | `BaseService.page/list/listAll/first/count(MapBuilder)` | JPA `Specification` | 单表实体动态条件 |
| 检索 VO / plan | `@SearchBean(tables="...")` + `@DbField("...")` | `SearchExecutor.page/list/listAll/first/count/sum(Class, MapBuilder)` | Bean Searcher | 多表 join / 标量子查询聚合 |

- 两条通路**同一协议**：条件、分页（`pageNo`/`pageSize`）、排序（`sort`/`order`）参数写法完全一致，仅执行入口不同。
- **手写 SQL 逃生通道**：`SearchExecutor.sqlList/sqlPage/sqlCount/sqlFirst`，仅用于 BS 模型表达不了的复杂报表 / 行锁，必须 `?`→命名参数绑定（`:name`）、禁止字符串拼接；租户 / 逻辑删除条件自己写进 SQL；排序用 `Sort` 对象、分页用 `PageParam` 注入，SQL 里不写 ORDER BY / 分页片段。

### 1.1 协议（MapBuilder）

controller 从 `HttpServletRequest` 取参，用 `MapUtils.flatBuilder(request.getParameterMap())` 转成协议对象，禁止逐个 `@RequestParam` 堆条件，禁止自造参数对象。

- 分隔符 **`_`**，运算符后缀：等于可省略，`ct`（包含）/ `eq` / `ne` / `gt` / `ge` / `lt` / `le` / `il`（in）/ `bt`（between）/ `nn`（非空）等，如 `username_ct=zhang`。
- 分页 `pageNo` / `pageSize`（1 基，缺省 1/10），排序 `sort=字段` + `order=asc|desc`。
- 未知字段静默忽略（前端杂项参数 `_t` / `callback` 不报错），非法运算符 / 值 fail-closed。
- 需要人为追加固定条件时用 `MapBuilder.put(field, value)` / `or(...)` / `page(...)`，不要拼裸 Map。

### 1.2 硬性禁止

- 禁止 `QueryUtilsX` / `QueryFilterX` / `OperatorX` / `@QueryPlanX` / `@TableX` / `@ColumnX` / `@JoinTableX` 等旧查询 API（已删除）。
- 禁止 JPA `findAll()` / `JpaRepository` 派生查询直接返回列表；禁止 service 手写拼 SQL 检索（逃生通道除外）。
- 检索 VO 用 `@SearchBean` + `@DbField`，不得与 JPA `@Entity` 混用在同一类上。

### 1.3 数据权限

租户 / 逻辑删除 / 数据权限由地基自动注入，业务**不在检索模型里手写** `tenant_id` / `deleted` 条件：

- JPA 通路：`JpaTenantFilterAspect` / `JpaDeletedFilterAspect` / `DataScopeAspect` 在 repository 层拼接。
- BS 通路：`TenantQueryFilter` / `LogicDeleteQueryFilter` / `DataScopeQueryFilter` 硬覆盖入参，前端无法篡改。
- 平台超管**不再跨租户查看**，所有角色一律当前租户隔离；无需 controller 手动注入 tenantId。

## 2. Controller 规范（强制）

- **只用 GET 和 POST**，不用 PUT / DELETE / PATCH。
- **GET** 承载查询：从 request 提取参数经 `MapUtils.flatBuilder` 转成协议对象走 data 模块（见 1.1）。
- **POST** 承载写操作与动作：请求体**必须是 JSON**，用 `@RequestBody` + DTO（带 `@Valid` 校验），不用 `@RequestParam` 堆参数。

### 2.1 通用 CRUD 分层（纯单表资源优先复用）

平台基础层已提供自下而上的通用 CRUD 骨架，纯单表维护型资源**不再手写** list/get/save/delete：

| 层 | 位置 | 职责 |
|---|---|---|
| `BaseService<E extends BaseEntity>` | matrix-boot-data | `get`（逻辑删除过滤，查不到返回 null）/`exists`/`list`/`page`/`count`（`MapBuilder` 协议，JPA 通路）/`save`/`delete`（逻辑删除）；写操作内部用 `require(id)` 兜 NOT_FOUND，差异方法留子类。Repository 须继承 `JpaSpecificationExecutor<E>` |
| `SearchExecutor` | matrix-boot-data | 检索 VO / plan 的统一门面（BS 通路）：`page/list/listAll/first/count/sum(Class, MapBuilder)` + 手写 SQL `sql*` 四动词；controller / service 直接注入 |
| `BaseCrudController<E,D,S>` | matrix-boot-web | 固定 list/get/save/delete 四个端点的 HTTP 契约与 Service 编排；构造器传 Service + 实体 Class + `SearchExecutor`；三处可覆盖点 `rewriteList(result, ctx)`（结果改写）/`toEntity`/`beforeDelete`；`/list` 走实体 JPA 通路、`/list/{plan}` 走 `@SearchPlan` 白名单 VO 的 BS 通路 |
| `@SearchPlan` | matrix-boot-web | 标注在 controller 类上，声明允许的检索 VO 白名单；`list/{plan}` 按 VO SimpleName 忽略大小写匹配，未声明即 404（fail-closed） |

- **系统字段命名固定**：租户字段一律 `tenantId`（列 `tenant_id`）、逻辑删除标记一律 `deleted`（列 `deleted`），JPA 切面与 BS 过滤器统一按字段名探测，不支持自定义字段名。
- 页码基准**全平台统一 1 基**（`PageParam`/`PageResult` 用 `pageNo`/`pageSize`），禁止 `PageRequest.of(page,size)` 的 0 基裸语义。
- **不继承基类的 controller**（多实体 / 多资源 / 强差异查询）：如 audit（双日志实体）、message（模板+消息+配置）、file（固定 OR 条件+DTO）、change-log（VO 转换+历史端点）——保留独立 Controller，查询直接注入 `SearchExecutor` 走 BS 通路，协议与基类完全一致。
- **强业务特化资源不接基类**：如 config（加密/明文遮蔽）、dict（平台兜底）、iam 授权动作——保留各自 Service/Controller，只让 Service 继承 `BaseService` 复用骨架。判定标准：写操作带业务规则（加密/兜底/唯一键/复杂装配）即不套 `save` 模板。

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
