from langchain_core.messages import HumanMessage
from langgraph.checkpoint.postgres import PostgresSaver
import os
from dotenv import load_dotenv
from langchain_deepseek import ChatDeepSeek
from rich import print as rprint

load_dotenv(verbose=True)
DEEPSEEK_API_KEY = os.getenv("DEEPSEEK_API_KEY")
DEEPSEEK_API_BASE = os.getenv("DEEPSEEK_BASE_URL")

print("=== 环境测试 ===")
print(f"DEEPSEEK_API_KEY: {DEEPSEEK_API_KEY[:10]}..." if DEEPSEEK_API_KEY else "未设置")
print(f"DEEPSEEK_API_BASE: {DEEPSEEK_API_BASE}")

try:
    model = ChatDeepSeek(
        model="deepseek-chat",
        api_key=DEEPSEEK_API_KEY,
        base_url=DEEPSEEK_API_BASE,
    )
    print("✅ 模型初始化成功")
    
    res = model.invoke([HumanMessage(content="你好")])
    print(f"✅ 模型调用成功: {res.content[:50]}...")
except Exception as e:
    print(f"❌ 模型调用失败: {e}")

try:
    DB_URL = "postgresql://langchain_user:abcd1234@127.0.0.1:15432/langchain_db?sslmode=disable"
    with PostgresSaver.from_conn_string(DB_URL) as checkpointer:
        checkpointer.setup()
        print("✅ PostgreSQL Checkpoint 连接成功")
except Exception as e:
    print(f"❌ PostgreSQL连接失败: {e}")

print("\n=== 环境配置完成 ===")